package chatbot;

import jakarta.servlet.ServletContext;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import model.Product;

/**
 * Điều phối chatbot: ưu tiên Gemini (nếu đã cấu hình API key), lỗi thì tự chuyển sang trợ lý nội bộ.
 * Lớp này không phụ thuộc HTTP/DB nên có thể kiểm thử độc lập.
 */
public final class ChatService {

    /** Một lượt hỏi–đáp đã hoàn tất. */
    public record Turn(String user, String bot) {
    }

    /** Kết quả trả về cho giao diện. source = "gemini" hoặc "local". */
    public record Reply(String text, List<Product> products, String source) {
    }

    private static final Logger LOG = Logger.getLogger(ChatService.class.getName());
    private static final int MAX_CARDS = 3;
    private static final int MAX_CATALOG_IN_PROMPT = 60;

    private final GeminiClient gemini; // null = chỉ dùng trợ lý nội bộ

    public ChatService(GeminiClient gemini) {
        this.gemini = gemini;
    }

    public boolean usesGemini() {
        return gemini != null;
    }

    /**
     * Cấu hình theo thứ tự ưu tiên: biến môi trường -> -D của JVM -> /WEB-INF/chatbot.properties.
     * Khoá: GEMINI_API_KEY, GEMINI_MODEL  (trong file: gemini.apiKey, gemini.model).
     */
    public static ChatService create(ServletContext ctx) {
        Properties file = new Properties();
        if (ctx != null) {
            try (InputStream in = ctx.getResourceAsStream("/WEB-INF/chatbot.properties")) {
                if (in != null) {
                    try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                        file.load(r);
                    }
                }
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Không đọc được chatbot.properties: {0}", e.getMessage());
            }
        }
        String key = firstNonBlank(System.getenv("GEMINI_API_KEY"), System.getProperty("GEMINI_API_KEY"),
                file.getProperty("gemini.apiKey"));
        String model = firstNonBlank(System.getenv("GEMINI_MODEL"), System.getProperty("GEMINI_MODEL"),
                file.getProperty("gemini.model"), GeminiClient.DEFAULT_MODEL);

        String baseUrl = firstNonBlank(System.getenv("GEMINI_BASE_URL"), System.getProperty("GEMINI_BASE_URL"),
                file.getProperty("gemini.baseUrl")); // tuỳ chọn: proxy / môi trường thử nghiệm

        if (key == null) {
            LOG.info("Chatbot: chưa có Gemini API key -> chạy bằng Trợ lý nội bộ (dữ liệu MySQL).");
            return new ChatService(null);
        }
        try {
            GeminiClient client = new GeminiClient(key, model, baseUrl);
            LOG.log(Level.INFO, "Chatbot: dùng Gemini model {0} (lỗi sẽ tự chuyển về Trợ lý nội bộ).", model);
            return new ChatService(client);
        } catch (IllegalArgumentException e) {
            LOG.log(Level.WARNING, "Cấu hình Gemini không hợp lệ ({0}) -> chạy bằng Trợ lý nội bộ.", e.getMessage());
            return new ChatService(null);
        }
    }

    public Reply answer(String message, List<Turn> history, List<Product> catalog) {
        LocalAdvisor.Result local = LocalAdvisor.advise(message, catalog);

        if (gemini != null && gemini.isAvailable()) {
            try {
                String text = cleanReply(gemini.generate(buildSystemPrompt(catalog), history, message));
                // Thẻ sản phẩm = đúng những cây chatbot vừa nhắc tên trong câu trả lời
                List<Product> cards = ProductMatcher.mentionedIn(text, catalog, MAX_CARDS);
                if (cards.isEmpty()) {
                    cards = local.products();
                }
                return new Reply(text, cards, "gemini");
            } catch (IOException | RuntimeException e) {
                // GeminiClient đã ghi log nguyên nhân; RuntimeException bất ngờ thì ghi thêm stack trace
                if (e instanceof RuntimeException) {
                    LOG.log(Level.WARNING, "Lỗi không mong đợi khi gọi Gemini", e);
                }
            }
        }
        return new Reply(local.reply(), local.products(), "local");
    }

    // ------------------------------------------------------------------ prompt

    static String buildSystemPrompt(List<Product> catalog) {
        StringBuilder sb = new StringBuilder(4096);
        sb.append("Bạn là \"Nghệ nhân\" – trợ lý tư vấn cây cảnh của cửa hàng Plants_Shop (15 Lương Văn Can, TP. Huế).\n");
        sb.append("QUY TẮC:\n");
        sb.append("- Trả lời bằng tiếng Việt, thân thiện, tối đa 4 câu ngắn. Chỉ dùng văn bản thuần: không markdown, không dấu * hay #.\n");
        sb.append("- Chỉ giới thiệu sản phẩm có trong DANH SÁCH SẢN PHẨM bên dưới và gọi đúng tên sản phẩm. ")
                .append("Không bịa giá, tồn kho, khuyến mãi hay chính sách. Sản phẩm hết hàng phải nói rõ là hết hàng.\n");
        sb.append("- Câu hỏi chăm sóc cây nói chung (vàng lá, úng rễ, tưới nước, bón phân...) thì trả lời bằng kiến thức làm vườn phổ thông, an toàn.\n");
        sb.append("- Câu hỏi ngoài chủ đề cây cảnh và mua hàng: từ chối lịch sự, một câu, rồi hướng khách quay lại chủ đề cây.\n");
        sb.append("- Thông tin cửa hàng: đổi trả cây trong 14 ngày; giao hỏa tốc 2 giờ nội thành; tư vấn miễn phí 1800 6868; ")
                .append("email hotro@plantsshop.vn. Chưa biết thì nói chưa rõ, đừng đoán.\n\n");
        sb.append("DANH SÁCH SẢN PHẨM:\n");
        if (catalog == null || catalog.isEmpty()) {
            sb.append("(Hiện không tải được danh sách sản phẩm – hãy nói rõ với khách và chỉ tư vấn chăm sóc chung.)\n");
        } else {
            int n = 0;
            for (Product p : catalog) {
                if (n++ >= MAX_CATALOG_IN_PROMPT) {
                    break;
                }
                sb.append("- ").append(p.getName());
                field(sb, "Danh mục", p.getCategoryName());
                sb.append(" | Giá: ").append(LocalAdvisor.money((long) p.getPrice()));
                sb.append(" | ").append(ProductMatcher.inStock(p) ? "còn hàng" : "hết hàng");
                field(sb, "Ánh sáng", p.getLightLevel());
                field(sb, "Tưới", p.getWaterFrequency());
                field(sb, "Độ khó", p.getCareDifficulty());
                field(sb, "Chăm sóc", LocalAdvisor.clip(p.getCareGuide(), 200));
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    private static void field(StringBuilder sb, String label, String value) {
        if (value != null && !value.isBlank()) {
            sb.append(" | ").append(label).append(": ").append(value.trim());
        }
    }

    /** Giao diện hiển thị văn bản thuần, nên gỡ markdown nếu model vẫn trả về. */
    static String cleanReply(String text) {
        String t = text == null ? "" : text.replace("\r", "");
        t = t.replaceAll("\\*\\*|__|`", "");
        t = t.replaceAll("(?m)^[ \\t]*[*\\-•][ \\t]+", "• ");
        t = t.replaceAll("(?m)^[ \\t]*#+[ \\t]*", "");
        t = t.replace("*", "");
        t = t.replaceAll("\\n{3,}", "\n\n").trim();
        if (t.length() > 1500) {
            int cut = t.lastIndexOf(' ', 1500);
            t = t.substring(0, cut > 750 ? cut : 1500).trim() + "…";
        }
        return t;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }

    /** Giữ lại tối đa {@code max} lượt gần nhất. */
    public static List<Turn> tail(List<Turn> all, int max) {
        int from = Math.max(0, all.size() - max);
        return new ArrayList<>(all.subList(from, all.size()));
    }
}
