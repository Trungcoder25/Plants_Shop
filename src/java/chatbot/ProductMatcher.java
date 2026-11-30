package chatbot;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import model.Product;

/**
 * Chuẩn hoá tiếng Việt và chấm điểm độ khớp giữa câu hỏi của khách với danh mục sản phẩm.
 *
 * Lý do tồn tại: bản cũ đem NGUYÊN CÂU của khách đi LIKE '%...%' trong SQL nên gần như
 * không bao giờ khớp ("Cây để bàn ít nắng" không nằm trong tên/mô tả cây nào). Ở đây ta tách
 * từ khoá, bỏ từ thừa và chấm điểm theo tên > danh mục > mô tả/cẩm nang.
 *
 * Lưu ý "bàn" (desk) và "bạn" (you) cùng thành "ban" khi bỏ dấu, nên:
 *  - Khách gõ CÓ dấu  -> so khớp giữ nguyên dấu.
 *  - Khách gõ KHÔNG dấu -> so khớp bỏ dấu cả hai phía.
 */
public final class ProductMatcher {

    private ProductMatcher() {
    }

    /** Một sản phẩm kèm điểm khớp. nameHit = khách nhắc đúng tên cây. */
    public static final class Match {

        public final Product product;
        public final int score;
        public final boolean nameHit;

        Match(Product product, int score, boolean nameHit) {
            this.product = product;
            this.score = score;
            this.nameHit = nameHit;
        }
    }

    private static final String[] STOP_WORDS = {
        "cây", "là", "và", "của", "cho", "tôi", "mình", "bạn", "em", "anh", "chị", "shop",
        "muốn", "cần", "tìm", "mua", "có", "không", "nào", "gì", "nhé", "nha", "ạ", "với",
        "thì", "này", "đó", "những", "các", "một", "hay", "hoặc", "để", "ở", "trong", "nên",
        "được", "bị", "phải", "làm", "sao", "thế", "như", "loại", "giúp", "hỏi", "xin", "chào",
        "ơi", "cái", "chậu", "rất", "khá", "hơi", "lắm", "vậy", "đang", "sẽ", "từ", "về",
        "tư", "vấn", "hello", "helo", "hi", "hey", "alo", "gợi", "ý", "giới", "thiệu"
    };

    private static final Set<String> STOP_ACCENT = Set.of(STOP_WORDS);
    private static final Set<String> STOP_PLAIN;

    static {
        Set<String> plain = new LinkedHashSet<>();
        for (String w : STOP_WORDS) {
            plain.add(stripAccents(w));
        }
        STOP_PLAIN = Set.copyOf(plain);
    }

    // ------------------------------------------------------------------ chuẩn hoá văn bản

    /** Có dấu tiếng Việt (dấu thanh, mũ, móc hoặc chữ đ) hay không. */
    public static boolean hasAccents(String s) {
        if (s == null) {
            return false;
        }
        String d = Normalizer.normalize(s, Normalizer.Form.NFD);
        for (int i = 0; i < d.length(); i++) {
            if (Character.getType(d.charAt(i)) == Character.NON_SPACING_MARK) {
                return true;
            }
        }
        return s.indexOf('đ') >= 0 || s.indexOf('Đ') >= 0;
    }

    /** Bỏ dấu, giữ nguyên dấu câu và chữ hoa/thường. */
    public static String stripAccents(String s) {
        if (s == null) {
            return "";
        }
        String t = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return t.replace('đ', 'd').replace('Đ', 'D');
    }

    /** Chữ thường, chỉ giữ chữ/số, mọi thứ khác thành 1 khoảng trắng. */
    public static String fold(String s, boolean stripAccents) {
        if (s == null) {
            return "";
        }
        String t = Normalizer.normalize(s, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
        if (stripAccents) {
            t = stripAccents(t);
        }
        StringBuilder sb = new StringBuilder(t.length());
        boolean lastSpace = true;
        for (int i = 0; i < t.length(); ) {
            int cp = t.codePointAt(i);
            i += Character.charCount(cp);
            if (Character.isLetterOrDigit(cp)) {
                sb.appendCodePoint(cp);
                lastSpace = false;
            } else if (!lastSpace) {
                sb.append(' ');
                lastSpace = true;
            }
        }
        int len = sb.length();
        return (len > 0 && sb.charAt(len - 1) == ' ') ? sb.substring(0, len - 1) : sb.toString();
    }

    /** Có chứa nguyên cụm từ (theo ranh giới từ) hay không. */
    public static boolean containsPhrase(String folded, String foldedPhrase) {
        if (foldedPhrase == null || foldedPhrase.isEmpty()) {
            return false;
        }
        return (" " + folded + " ").contains(" " + foldedPhrase + " ");
    }

    /** Các từ khoá có nghĩa (đã bỏ từ thừa) của câu đã fold. */
    public static List<String> contentTokens(String folded, boolean plain) {
        Set<String> stop = plain ? STOP_PLAIN : STOP_ACCENT;
        Set<String> out = new LinkedHashSet<>();
        if (!folded.isEmpty()) {
            for (String t : folded.split(" ")) {
                boolean digit = !t.isEmpty() && Character.isDigit(t.charAt(0));
                if (!stop.contains(t) && (t.length() >= 2 || digit)) {
                    out.add(t);
                }
            }
        }
        return new ArrayList<>(out);
    }

    public static boolean inStock(Product p) {
        return p.getStock() > 0;
    }

    // ------------------------------------------------------------------ chấm điểm sản phẩm

    /**
     * Xếp hạng sản phẩm theo câu hỏi.
     *
     * @param message khách hàng nhập
     * @param extraPhrases cụm từ bổ sung theo ý định (vd. "chịu bóng" cho câu hỏi cây để bàn)
     * @param useTokens có dùng từ khoá trong câu hỏi để chấm điểm không
     * @param minScore điểm tối thiểu mới được đưa vào kết quả
     */
    public static List<Match> rank(String message, Collection<String> extraPhrases, boolean useTokens,
            List<Product> catalog, int minScore) {
        List<Match> result = new ArrayList<>();
        if (catalog == null || catalog.isEmpty()) {
            return result;
        }
        boolean plain = !hasAccents(message);
        String q = fold(message, plain);
        List<String> tokens = useTokens ? contentTokens(q, plain) : List.of();
        List<String> phrases = new ArrayList<>();
        if (extraPhrases != null) {
            for (String ph : extraPhrases) {
                String f = fold(ph, plain);
                if (!f.isEmpty()) {
                    phrases.add(f);
                }
            }
        }

        for (Product p : catalog) {
            String name = fold(p.getName(), plain);
            String category = fold(p.getCategoryName(), plain);
            String rest = fold(String.join(" ", nz(p.getLightLevel()), nz(p.getWaterFrequency()),
                    nz(p.getCareDifficulty()), nz(p.getDescription()), nz(p.getCareGuide())), plain);

            int score = 0;
            boolean nameHit = false;

            if (useTokens && namedIn(q, name, tokens)) {
                score += 10;
                nameHit = true;
            }
            for (String t : tokens) {
                score += weight(t, name, category, rest);
            }
            for (String ph : phrases) {
                score += weight(ph, name, category, rest);
            }
            if (score >= Math.max(1, minScore)) {
                result.add(new Match(p, score, nameHit));
            }
        }

        result.sort(Comparator
                .comparingInt((Match m) -> m.score).reversed()
                .thenComparing((Match m) -> inStock(m.product) ? 0 : 1)
                .thenComparing((Match m) -> -m.product.getId()));
        return result;
    }

    /**
     * Khách có nhắc đúng tên cây không? Chấp nhận: gõ đủ tên ("kim tiền"), gõ 2 từ đầu của tên dài
     * ("trầu bà" cho "Trầu Bà Đế Vương"), hoặc mọi từ khoá của khách đều nằm trong tên
     * (một từ khoá đơn phải dài >= 4 ký tự để tránh nhầm, ví dụ "bàng").
     */
    private static boolean namedIn(String q, String foldedName, List<String> tokens) {
        String core = coreName(foldedName);
        if (core.length() >= 3 && containsPhrase(q, core)) {
            return true;
        }
        String[] words = core.split(" ");
        if (words.length >= 3) {
            String firstTwo = words[0] + " " + words[1];
            if (firstTwo.length() >= 4 && containsPhrase(q, firstTwo)) {
                return true;
            }
        }
        if (tokens.isEmpty() || (tokens.size() == 1 && tokens.get(0).length() < 4)) {
            return false;
        }
        for (String t : tokens) {
            if (!containsPhrase(foldedName, t)) {
                return false;
            }
        }
        return true;
    }

    private static int weight(String term, String name, String category, String rest) {
        if (containsPhrase(name, term)) {
            return 4;
        }
        if (containsPhrase(category, term)) {
            return 2;
        }
        return containsPhrase(rest, term) ? 1 : 0;
    }

    /** "cây kim tiền" -> "kim tiền" (khách thường không gõ chữ "cây"). */
    private static String coreName(String foldedName) {
        if (foldedName.startsWith("cây ")) {
            return foldedName.substring(4);
        }
        if (foldedName.startsWith("cay ")) {
            return foldedName.substring(4);
        }
        return foldedName;
    }

    // ------------------------------------------------------------------ nhận diện sản phẩm trong câu trả lời

    /**
     * Tìm các sản phẩm được NHẮC TÊN trong câu trả lời của AI (theo thứ tự xuất hiện) để gắn thẻ mua hàng,
     * nhờ vậy thẻ luôn khớp với nội dung chatbot vừa nói.
     */
    public static List<Product> mentionedIn(String reply, List<Product> catalog, int limit) {
        List<Product> out = new ArrayList<>();
        if (reply == null || catalog == null || catalog.isEmpty()) {
            return out;
        }
        String hay = " " + fold(reply, true) + " ";
        List<int[]> found = new ArrayList<>(); // {chỉ số trong catalog, vị trí xuất hiện}
        for (int i = 0; i < catalog.size(); i++) {
            String full = fold(catalog.get(i).getName(), true);
            String core = coreName(full);
            List<String> candidates = new ArrayList<>();
            candidates.add(full);
            candidates.add(core);
            String[] words = core.split(" ");
            if (words.length >= 3) {
                candidates.add(words[0] + " " + words[1]);
            }
            int best = Integer.MAX_VALUE;
            for (String c : candidates) {
                if (c.length() < 4) {
                    continue;
                }
                int idx = hay.indexOf(" " + c + " ");
                if (idx >= 0 && idx < best) {
                    best = idx;
                }
            }
            if (best != Integer.MAX_VALUE) {
                found.add(new int[]{i, best});
            }
        }
        found.sort(Comparator.comparingInt((int[] a) -> a[1]));
        for (int[] f : found) {
            if (out.size() >= limit) {
                break;
            }
            out.add(catalog.get(f[0]));
        }
        return out;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
