package controller;

import chatbot.ChatService;
import chatbot.Json;
import data.dao.ProductDAO;
import data.impl.ProductImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import model.Product;

/**
 * API chatbot: POST /api/chatbot  (message=...)  ->  {"reply":"...","source":"gemini|local","products":[...]}
 *                POST /api/chatbot  (reset=1)     ->  xoá lịch sử hội thoại trong session.
 *
 * Servlet chỉ lo phần HTTP (kiểm tra đầu vào, giới hạn tốc độ, lịch sử theo session, JSON);
 * toàn bộ logic trả lời nằm trong package chatbot.
 */
@WebServlet(name = "ChatBotServlet", urlPatterns = {"/api/chatbot"})
public class ChatBotServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ChatBotServlet.class.getName());

    private static final int MAX_MESSAGE_LENGTH = 500;
    private static final int MAX_HISTORY_TURNS = 6;
    private static final int MAX_TURN_CHARS = 600;
    private static final String HISTORY_ATTR = "chatbot.history";

    // Giới hạn tốc độ theo IP: endpoint công khai + Gemini có hạn mức -> tránh bị spam làm cạn quota
    private static final int RATE_LIMIT_PER_MINUTE = 15;
    private static final Map<String, Deque<Long>> HITS = new ConcurrentHashMap<>();

    // Danh mục sản phẩm lưu tạm 60 giây để mỗi tin nhắn không phải truy vấn MySQL lại
    private static final long CATALOG_TTL_MS = 60_000;

    private final ProductDAO productDao = new ProductImpl();
    private volatile List<Product> catalogCache = List.of();
    private volatile long catalogLoadedAt;
    private ChatService service;

    @Override
    public void init() throws ServletException {
        service = ChatService.create(getServletContext());
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader("Allow", "POST");
        writeJson(response, HttpServletResponse.SC_METHOD_NOT_ALLOWED, "{\"error\":\"Chỉ hỗ trợ POST\"}");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        if ("1".equals(request.getParameter("reset"))) {
            HttpSession s = request.getSession(false);
            if (s != null) {
                s.removeAttribute(HISTORY_ATTR);
            }
            writeJson(response, HttpServletResponse.SC_OK, "{\"ok\":true}");
            return;
        }

        String message = request.getParameter("message");
        message = message == null ? "" : message.trim();
        if (message.isEmpty()) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST, "{\"error\":\"Bạn chưa nhập câu hỏi.\"}");
            return;
        }
        if (message.length() > MAX_MESSAGE_LENGTH) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"error\":\"Câu hỏi quá dài (tối đa " + MAX_MESSAGE_LENGTH + " ký tự).\"}");
            return;
        }
        if (!allow(request.getRemoteAddr())) {
            response.setHeader("Retry-After", "30");
            writeJson(response, 429, "{\"error\":\"Bạn gửi hơi nhanh, đợi vài giây rồi hỏi tiếp nhé!\"}");
            return;
        }

        try {
            HttpSession session = request.getSession(true);
            List<ChatService.Turn> history = historyOf(session);

            ChatService.Reply reply = service.answer(message, ChatService.tail(history, MAX_HISTORY_TURNS), catalog());

            synchronized (history) {
                history.add(new ChatService.Turn(clip(message), clip(reply.text())));
                while (history.size() > MAX_HISTORY_TURNS * 2) {
                    history.remove(0);
                }
            }
            writeJson(response, HttpServletResponse.SC_OK, toJson(reply));
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Chatbot gặp lỗi không mong đợi", e);
            writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "{\"error\":\"Chatbot đang gặp sự cố, bạn thử lại sau giây lát nhé.\"}");
        }
    }

    // ------------------------------------------------------------------ dữ liệu

    private List<Product> catalog() {
        long now = System.currentTimeMillis();
        List<Product> cached = catalogCache;
        if (!cached.isEmpty() && now - catalogLoadedAt < CATALOG_TTL_MS) {
            return cached;
        }
        List<Product> fresh = productDao.getAll();
        if (fresh != null && !fresh.isEmpty()) { // không cache kết quả rỗng (DB lỗi thoáng qua)
            catalogCache = List.copyOf(fresh);
            catalogLoadedAt = now;
            return catalogCache;
        }
        return cached; // DB đang lỗi: dùng bản cũ nếu có
    }

    @SuppressWarnings("unchecked")
    private static List<ChatService.Turn> historyOf(HttpSession session) {
        synchronized (session) {
            Object h = session.getAttribute(HISTORY_ATTR);
            if (h instanceof List) {
                return (List<ChatService.Turn>) h;
            }
            List<ChatService.Turn> created = new ArrayList<>();
            session.setAttribute(HISTORY_ATTR, created);
            return created;
        }
    }

    private static String clip(String s) {
        return s.length() <= MAX_TURN_CHARS ? s : s.substring(0, MAX_TURN_CHARS);
    }

    private static boolean allow(String key) {
        long now = System.currentTimeMillis();
        if (HITS.size() > 5000) {
            HITS.clear();
        }
        Deque<Long> q = HITS.computeIfAbsent(key == null ? "?" : key, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() > 60_000) {
                q.pollFirst();
            }
            if (q.size() >= RATE_LIMIT_PER_MINUTE) {
                return false;
            }
            q.addLast(now);
            return true;
        }
    }

    // ------------------------------------------------------------------ JSON

    private static String toJson(ChatService.Reply r) {
        StringBuilder sb = new StringBuilder(512);
        sb.append("{\"reply\":").append(Json.quote(r.text()));
        sb.append(",\"source\":").append(Json.quote(r.source()));
        sb.append(",\"products\":[");
        for (int i = 0; i < r.products().size(); i++) {
            Product p = r.products().get(i);
            if (i > 0) {
                sb.append(',');
            }
            sb.append("{\"id\":").append(p.getId())
                    .append(",\"name\":").append(Json.quote(p.getName()))
                    .append(",\"price\":").append((long) p.getPrice())
                    .append(",\"image\":").append(Json.quote(p.getImage()))
                    .append(",\"inStock\":").append(p.getStock() > 0)
                    .append('}');
        }
        return sb.append("]}").toString();
    }

    private static void writeJson(HttpServletResponse response, int status, String json) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json; charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        try (PrintWriter out = response.getWriter()) {
            out.print(json);
        }
    }

    @Override
    public String getServletInfo() {
        return "Chatbot tư vấn cây cảnh (Gemini + trợ lý nội bộ)";
    }
}
