package chatbot;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Gọi Gemini (Google AI Studio) qua REST bằng HttpClient của JDK.
 *
 * So với bản cũ:
 *  - Tên model cấu hình được (model cũ bị Google ngừng/đổi tên là nguyên nhân hay gặp khiến chatbot "câm").
 *  - API key gửi qua header x-goog-api-key, không nằm trong URL nên không lọt vào log.
 *  - Đọc JSON bằng parser thật (đúng Unicode, dấu nháy, xuống dòng) thay vì cắt chuỗi thủ công.
 *  - Lỗi HTTP (404/429/403...) được ghi log rõ ràng thay vì nuốt im lặng.
 *  - Sau mỗi lỗi tạm nghỉ ngắn để không dội thêm request vào API đang lỗi/hết quota.
 */
public final class GeminiClient {

    /** Model ổn định hiện tại theo tài liệu Google; đổi bằng gemini.model / biến môi trường GEMINI_MODEL. */
    public static final String DEFAULT_MODEL = "gemini-3.5-flash";
    public static final String DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com/v1beta";

    private static final Logger LOG = Logger.getLogger(GeminiClient.class.getName());
    private static final Pattern SAFE_MODEL = Pattern.compile("[A-Za-z0-9._-]{1,80}");
    private static final long COOLDOWN_MS = 30_000;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private volatile long pausedUntil;

    public GeminiClient(String apiKey, String model, String baseUrl) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("Thiếu Gemini API key");
        }
        if (model == null || !SAFE_MODEL.matcher(model).matches()) {
            throw new IllegalArgumentException("Tên model không hợp lệ: " + model);
        }
        this.apiKey = apiKey.trim();
        this.model = model;
        this.baseUrl = (baseUrl == null || baseUrl.isBlank()) ? DEFAULT_BASE_URL : baseUrl.replaceAll("/+$", "");
    }

    public String getModel() {
        return model;
    }

    /** false trong khoảng nghỉ ngắn sau một lần lỗi. */
    public boolean isAvailable() {
        return System.currentTimeMillis() >= pausedUntil;
    }

    /**
     * @param systemPrompt vai trò + dữ liệu cửa hàng
     * @param history các lượt hội thoại trước (cũ -> mới)
     * @param userMessage câu hỏi hiện tại
     * @return nội dung trả lời dạng văn bản
     * @throws IOException mọi lỗi mạng / HTTP / dữ liệu trả về không dùng được
     */
    public String generate(String systemPrompt, List<ChatService.Turn> history, String userMessage) throws IOException {
        String body = buildRequestBody(systemPrompt, history, userMessage);
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/models/" + model + ":generateContent"))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw fail("Bị ngắt khi chờ Gemini", null);
        } catch (IOException e) {
            throw fail("Không kết nối được Gemini (" + e.getClass().getSimpleName() + ": " + e.getMessage() + ")", e);
        }

        int status = response.statusCode();
        if (status / 100 != 2) {
            throw fail("Gemini trả HTTP " + status + " – " + describeError(response.body()) + hint(status), null);
        }
        try {
            return extractText(response.body());
        } catch (IOException e) {
            throw fail(e.getMessage(), null);
        }
    }

    // ------------------------------------------------------------------ dựng request / đọc response

    static String buildRequestBody(String systemPrompt, List<ChatService.Turn> history, String userMessage) {
        StringBuilder b = new StringBuilder(2048);
        b.append("{\"systemInstruction\":{\"parts\":[{\"text\":").append(Json.quote(systemPrompt)).append("}]},");
        b.append("\"contents\":[");
        for (ChatService.Turn t : history) {
            b.append("{\"role\":\"user\",\"parts\":[{\"text\":").append(Json.quote(t.user())).append("}]},");
            b.append("{\"role\":\"model\",\"parts\":[{\"text\":").append(Json.quote(t.bot())).append("}]},");
        }
        b.append("{\"role\":\"user\",\"parts\":[{\"text\":").append(Json.quote(userMessage)).append("}]}],");
        b.append("\"generationConfig\":{\"temperature\":0.6,\"maxOutputTokens\":1024}}");
        return b.toString();
    }

    /** Ghép các phần "text" của ứng viên đầu tiên (bỏ phần "thought" nếu model trả kèm). */
    static String extractText(String responseBody) throws IOException {
        Object root;
        try {
            root = Json.parse(responseBody);
        } catch (IllegalArgumentException e) {
            throw new IOException("Phản hồi Gemini không phải JSON hợp lệ: " + e.getMessage());
        }
        StringBuilder sb = new StringBuilder();
        Object parts = Json.path(root, "candidates", 0, "content", "parts");
        if (parts instanceof List) {
            for (Object p : (List<?>) parts) {
                if (p instanceof Map) {
                    Map<?, ?> part = (Map<?, ?>) p;
                    if (Boolean.TRUE.equals(part.get("thought"))) {
                        continue;
                    }
                    if (part.get("text") instanceof String) {
                        sb.append((String) part.get("text"));
                    }
                }
            }
        }
        String text = sb.toString().trim();
        if (text.isEmpty()) {
            Object block = Json.path(root, "promptFeedback", "blockReason");
            Object finish = Json.path(root, "candidates", 0, "finishReason");
            throw new IOException("Gemini không trả về nội dung (blockReason=" + block + ", finishReason=" + finish + ")");
        }
        return text;
    }

    private static String describeError(String body) {
        try {
            Object root = Json.parse(body);
            Object msg = Json.path(root, "error", "message");
            Object st = Json.path(root, "error", "status");
            String m = msg instanceof String ? (String) msg : String.valueOf(body);
            m = m.replaceAll("\\s+", " ");
            return (st != null ? st + ": " : "") + (m.length() > 300 ? m.substring(0, 300) + "…" : m);
        } catch (RuntimeException e) {
            String m = body == null ? "" : body.replaceAll("\\s+", " ");
            return m.length() > 200 ? m.substring(0, 200) + "…" : m;
        }
    }

    private static String hint(int status) {
        switch (status) {
            case 400:
            case 401:
            case 403:
                return " → Kiểm tra lại API key (đúng key, còn hiệu lực, không bị Google khóa).";
            case 404:
                return " → Model không tồn tại hoặc đã bị ngừng: đổi gemini.model trong chatbot.properties "
                        + "(xem https://ai.google.dev/gemini-api/docs/models).";
            case 429:
                return " → Hết quota / gửi quá nhanh (gói miễn phí giới hạn khá thấp).";
            default:
                return "";
        }
    }

    private IOException fail(String message, Throwable cause) {
        pausedUntil = System.currentTimeMillis() + COOLDOWN_MS;
        LOG.log(Level.WARNING, "[Gemini/{0}] {1} – tạm dùng trợ lý nội bộ trong {2}s",
                new Object[]{model, message, COOLDOWN_MS / 1000});
        return cause == null ? new IOException(message) : new IOException(message, cause);
    }
}
