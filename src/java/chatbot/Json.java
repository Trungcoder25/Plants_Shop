package chatbot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JSON tối giản, không cần thư viện ngoài:
 *  - quote(): escape chuỗi để ghép vào JSON một cách an toàn (xử lý cả ký tự điều khiển).
 *  - parse(): đọc JSON (kể cả \\uXXXX) để lấy kết quả trả về từ Gemini.
 * Object -> Map, mảng -> List, số -> Double, chuỗi -> String, true/false -> Boolean, null -> null.
 */
public final class Json {

    private Json() {
    }

    /** Trả về chuỗi JSON có dấu nháy kép bao quanh; null -> literal null. */
    public static String quote(String s) {
        if (s == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(s.length() + 16).append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\u2028':
                    sb.append("\\u2028");
                    break;
                case '\u2029':
                    sb.append("\\u2029");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.append('"').toString();
    }

    public static Object parse(String text) {
        if (text == null) {
            throw new IllegalArgumentException("JSON rỗng");
        }
        Parser p = new Parser(text);
        p.skipWs();
        Object v = p.value(0);
        p.skipWs();
        if (p.i != text.length()) {
            throw p.error("Còn dữ liệu thừa sau JSON");
        }
        return v;
    }

    /**
     * Đi theo đường dẫn, ví dụ path(root, "candidates", 0, "content", "parts").
     * Khóa String -> Map, khóa Integer -> List. Thiếu bất kỳ mắt xích nào thì trả về null.
     */
    public static Object path(Object root, Object... keys) {
        Object cur = root;
        for (Object k : keys) {
            if (cur instanceof Map && k instanceof String) {
                cur = ((Map<?, ?>) cur).get(k);
            } else if (cur instanceof List && k instanceof Integer) {
                List<?> l = (List<?>) cur;
                int idx = (Integer) k;
                cur = (idx >= 0 && idx < l.size()) ? l.get(idx) : null;
            } else {
                return null;
            }
        }
        return cur;
    }

    private static final class Parser {

        private static final int MAX_DEPTH = 64;
        private final String s;
        private int i;

        Parser(String s) {
            this.s = s;
        }

        IllegalArgumentException error(String msg) {
            return new IllegalArgumentException(msg + " (vị trí " + i + ")");
        }

        void skipWs() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
                i++;
            }
        }

        Object value(int depth) {
            if (depth > MAX_DEPTH) {
                throw error("JSON lồng quá sâu");
            }
            if (i >= s.length()) {
                throw error("JSON bị cắt cụt");
            }
            char c = s.charAt(i);
            switch (c) {
                case '{':
                    return object(depth);
                case '[':
                    return array(depth);
                case '"':
                    return string();
                case 't':
                    literal("true");
                    return Boolean.TRUE;
                case 'f':
                    literal("false");
                    return Boolean.FALSE;
                case 'n':
                    literal("null");
                    return null;
                default:
                    return number();
            }
        }

        private void literal(String word) {
            if (!s.startsWith(word, i)) {
                throw error("Giá trị không hợp lệ");
            }
            i += word.length();
        }

        private Map<String, Object> object(int depth) {
            Map<String, Object> map = new LinkedHashMap<>();
            i++; // {
            skipWs();
            if (i < s.length() && s.charAt(i) == '}') {
                i++;
                return map;
            }
            while (true) {
                skipWs();
                if (i >= s.length() || s.charAt(i) != '"') {
                    throw error("Thiếu tên khóa");
                }
                String key = string();
                skipWs();
                if (i >= s.length() || s.charAt(i) != ':') {
                    throw error("Thiếu dấu ':'");
                }
                i++;
                skipWs();
                map.put(key, value(depth + 1));
                skipWs();
                if (i >= s.length()) {
                    throw error("JSON bị cắt cụt");
                }
                char c = s.charAt(i++);
                if (c == '}') {
                    return map;
                }
                if (c != ',') {
                    throw error("Thiếu dấu ',' hoặc '}'");
                }
            }
        }

        private List<Object> array(int depth) {
            List<Object> list = new ArrayList<>();
            i++; // [
            skipWs();
            if (i < s.length() && s.charAt(i) == ']') {
                i++;
                return list;
            }
            while (true) {
                skipWs();
                list.add(value(depth + 1));
                skipWs();
                if (i >= s.length()) {
                    throw error("JSON bị cắt cụt");
                }
                char c = s.charAt(i++);
                if (c == ']') {
                    return list;
                }
                if (c != ',') {
                    throw error("Thiếu dấu ',' hoặc ']'");
                }
            }
        }

        private String string() {
            i++; // dấu " mở
            StringBuilder sb = new StringBuilder();
            while (i < s.length()) {
                char c = s.charAt(i++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c != '\\') {
                    sb.append(c);
                    continue;
                }
                if (i >= s.length()) {
                    break;
                }
                char e = s.charAt(i++);
                switch (e) {
                    case '"':
                        sb.append('"');
                        break;
                    case '\\':
                        sb.append('\\');
                        break;
                    case '/':
                        sb.append('/');
                        break;
                    case 'b':
                        sb.append('\b');
                        break;
                    case 'f':
                        sb.append('\f');
                        break;
                    case 'n':
                        sb.append('\n');
                        break;
                    case 'r':
                        sb.append('\r');
                        break;
                    case 't':
                        sb.append('\t');
                        break;
                    case 'u':
                        if (i + 4 > s.length()) {
                            throw error("Mã \\u bị cắt cụt");
                        }
                        try {
                            sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                        } catch (NumberFormatException ex) {
                            throw error("Mã \\u không hợp lệ");
                        }
                        i += 4;
                        break;
                    default:
                        throw error("Escape không hợp lệ");
                }
            }
            throw error("Chuỗi không được đóng");
        }

        private Double number() {
            int start = i;
            while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) {
                i++;
            }
            if (start == i) {
                throw error("Ký tự không hợp lệ");
            }
            try {
                return Double.valueOf(s.substring(start, i));
            } catch (NumberFormatException ex) {
                throw error("Số không hợp lệ");
            }
        }
    }
}
