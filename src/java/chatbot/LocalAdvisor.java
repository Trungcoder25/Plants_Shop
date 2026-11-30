package chatbot;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import model.Product;

/**
 * Trợ lý nội bộ (không cần Internet / API key): nhận diện ý định bằng luật + dữ liệu thật trong MySQL.
 * Dùng làm chế độ chạy chính khi chưa cấu hình Gemini, và làm phương án dự phòng khi Gemini lỗi.
 */
public final class LocalAdvisor {

    private LocalAdvisor() {
    }

    public record Result(String reply, List<Product> products) {
    }

    private static final int MAX_CARDS = 3;

    private static final String HOTLINE = "1800 6868";

    /** Một luật ý định: cụm từ kích hoạt, cụm từ mở rộng để tìm sản phẩm và câu trả lời. */
    private record Rule(String id, String[] phrases, String[] expand, boolean useTokens, int minScore,
            String base, String foundSuffix, String noneSuffix) {
    }

    private static Rule rule(String id, String[] phrases, String[] expand, boolean useTokens, int minScore,
            String base, String foundSuffix, String noneSuffix) {
        return new Rule(id, phrases, expand, useTokens, minScore, base, foundSuffix, noneSuffix);
    }

    private static final String[] NONE = {};

    /** Các luật xét TRƯỚC khi tra tên sản phẩm cụ thể: chính sách và bệnh cây. */
    private static final List<Rule> FIRST_RULES = List.of(
            rule("policy",
                    new String[]{"đổi trả", "hoàn tiền", "hoàn trả", "bảo hành", "giao hàng", "vận chuyển", "phí ship",
                        "phí giao", "ship", "hỏa tốc", "liên hệ", "hotline", "số điện thoại", "địa chỉ",
                        "cửa hàng ở đâu", "email", "mở cửa"},
                    NONE, false, 1,
                    "Plants_Shop hỗ trợ đổi trả cây trong 14 ngày và giao hỏa tốc 2 giờ trong nội thành. "
                    + "Phí vận chuyển cùng tiến độ miễn phí vận chuyển được hiển thị ngay trong giỏ hàng. "
                    + "Bạn cần tư vấn trực tiếp có thể gọi " + HOTLINE + " (miễn phí), ghé 15 Lương Văn Can, TP. Huế "
                    + "hoặc email hotro@plantsshop.vn nhé.",
                    "", ""),
            rule("root_rot",
                    new String[]{"úng rễ", "úng nước", "thối rễ", "rễ thối", "ngập úng", "rễ đen", "rễ bị"},
                    new String[]{"phân bón", "dinh dưỡng", "phục hồi"}, false, 1,
                    "Cây bị úng rễ cần cứu nhanh: nhấc cây khỏi chậu, cắt bỏ phần rễ đen và mềm nhũn rồi để rễ ráo "
                    + "trong bóng mát vài giờ. Sau đó trồng lại vào giá thể khô, thoát nước tốt (trộn thêm perlite hoặc sỏi nhỏ) "
                    + "và chưa tưới trong 5–7 ngày. Khi cây ra lá non thì bón phân hữu cơ loãng để phục hồi bộ rễ.",
                    " Mình gợi ý sản phẩm hỗ trợ phục hồi ở bên dưới nhé.", ""),
            rule("yellow_leaf",
                    new String[]{"vàng lá", "lá vàng", "ngả vàng", "vàng úa", "úa vàng", "lá úa", "vàng ngọn"},
                    new String[]{"phân bón", "dinh dưỡng", "phục hồi"}, false, 1,
                    "Lá vàng thường do tưới quá nhiều gây úng rễ, chậu không thoát nước hoặc cây thiếu sáng; vài lá già "
                    + "dưới gốc vàng dần cũng có thể là hiện tượng tự nhiên. Bạn thử ấn ngón tay sâu 2–3 cm xuống đất "
                    + "(còn ướt thì chưa tưới), cắt bỏ lá vàng bằng kéo sạch và đưa cây ra nơi nhiều ánh sáng gián tiếp. "
                    + "Nếu rễ đã đen và nhũn thì xử lý như úng rễ, còn rễ khỏe thì bón dinh dưỡng loãng để cây hồi phục.",
                    " Mình gợi ý sản phẩm hỗ trợ phục hồi ở bên dưới nhé.", ""),
            rule("pest",
                    new String[]{"sâu", "rệp", "bọ", "nhện đỏ", "côn trùng", "phấn trắng", "nấm", "mốc"},
                    NONE, false, 1,
                    "Khi cây bị sâu, rệp hay nấm mốc, bạn nên cách ly cây bệnh, lau sạch lá bằng khăn ẩm, cắt bỏ phần hư "
                    + "rồi phun dung dịch xà phòng loãng hoặc dầu neem vào chiều mát. Giữ cây thoáng gió và không để đất quá ẩm "
                    + "để hạn chế tái phát. Nếu cây bị nặng, bạn gọi " + HOTLINE + " để nghệ nhân hỗ trợ trực tiếp nhé.",
                    "", ""),
            rule("wilt",
                    new String[]{"héo", "rũ lá", "rũ", "rụng lá", "lá rụng", "khô lá", "cháy lá", "khô đầu lá",
                        "quăn lá", "đốm nâu", "đốm lá"},
                    NONE, false, 1,
                    "Cây héo, rũ hoặc rụng lá thường do tưới quá ít hay quá nhiều, đổi chỗ đột ngột, thiếu sáng hoặc "
                    + "gió điều hòa thổi thẳng vào. Bạn kiểm tra đất trước: đất khô thì tưới thấm đều, đất còn ướt thì "
                    + "ngưng tưới và để cây ở nơi thoáng. Cho mình biết tên cây để mình tư vấn kỹ hơn nhé.",
                    "", ""),
            rule("disease",
                    new String[]{"bệnh", "cứu cây", "cây chết", "sắp chết", "sắp héo"},
                    NONE, false, 1,
                    "Bạn cho mình biết triệu chứng cụ thể (lá vàng, rụng lá, rễ thối, có sâu...) và loại cây đang trồng "
                    + "nhé, mình sẽ hướng dẫn cách xử lý phù hợp.",
                    "", ""));

    /** Các luật xét SAU khi tra tên sản phẩm cụ thể. */
    private static final List<Rule> SECOND_RULES = List.of(
            rule("fertilizer",
                    new String[]{"phân bón", "bón phân", "dinh dưỡng", "thuốc dưỡng"},
                    new String[]{"phân bón"}, true, 2,
                    "Cây trồng chậu nên bón phân loãng khoảng 2–4 tuần một lần trong mùa cây sinh trưởng; đừng bón khi cây "
                    + "đang yếu, mới thay chậu hoặc đất đang khô. Phân hữu cơ an toàn hơn cho người mới chơi cây.",
                    " Mình gợi ý sản phẩm ở bên dưới nhé.",
                    " Hiện mình chưa thấy sản phẩm phân bón trong cửa hàng, bạn gọi " + HOTLINE + " để được tư vấn thêm nhé."),
            rule("water",
                    new String[]{"tưới", "tưới nước", "bao lâu tưới", "tưới mấy lần"},
                    NONE, false, 1,
                    "Nguyên tắc chung: chỉ tưới khi lớp đất mặt đã khô sâu khoảng 2–3 cm, tưới thấm đến khi nước thoát ra "
                    + "lỗ đáy chậu rồi đổ bỏ nước thừa ở đĩa. Sen đá và cây mọng nước cần tưới thưa hơn nhiều so với cây lá to "
                    + "ưa ẩm. Bạn cho mình biết tên cây để mình nêu lịch tưới cụ thể nhé.",
                    "", ""),
            rule("lowlight",
                    new String[]{"để bàn", "bàn làm việc", "trên bàn", "bàn học", "văn phòng", "trong nhà", "trong phòng",
                        "phòng ngủ", "phòng khách", "ít nắng", "thiếu sáng", "thiếu nắng", "ánh sáng yếu", "chịu bóng",
                        "nhà vệ sinh", "toilet"},
                    new String[]{"chịu bóng", "ít nắng", "ánh sáng yếu", "trong nhà", "để bàn", "văn phòng"}, true, 1,
                    "Với bàn làm việc hoặc không gian trong nhà ít nắng, bạn nên chọn cây chịu bóng và ít kén chăm sóc; "
                    + "đặt gần cửa sổ, tránh gió điều hòa thổi thẳng và chỉ tưới khi đất đã khô.",
                    " Các mẫu bên dưới là gợi ý từ cửa hàng:",
                    " Hiện mình chưa tìm thấy mẫu phù hợp trong cửa hàng, bạn vào mục Sản phẩm và lọc theo mức độ ánh sáng "
                    + "để xem thêm nhé."),
            rule("fengshui",
                    new String[]{"phong thủy", "tài lộc", "may mắn", "thu hút tiền", "hợp mệnh", "vượng khí", "quà tặng",
                        "làm quà", "khai trương", "tân gia"},
                    new String[]{"phong thủy", "tài lộc", "may mắn", "kim tiền", "kim ngân", "phát tài"}, true, 1,
                    "Về phong thủy, bạn nên chọn cây có ý nghĩa tài lộc, may mắn và đặt ở nơi sáng sủa, gọn gàng như bàn làm "
                    + "việc, quầy thu ngân hay phòng khách; chăm cây đều đặn vì cây khỏe mới \"vượng\".",
                    " Các mẫu bên dưới là gợi ý từ cửa hàng:",
                    " Hiện mình chưa thấy mẫu phong thủy rõ ràng trong cửa hàng, bạn xem mục Sản phẩm hoặc gọi " + HOTLINE
                    + " để nghệ nhân chọn giúp nhé."),
            rule("easy",
                    new String[]{"dễ chăm", "dễ trồng", "dễ sống", "ít chăm", "người mới", "mới chơi", "mới bắt đầu",
                        "hay quên tưới", "bận rộn", "lười"},
                    new String[]{"dễ", "ít chăm", "chịu hạn"}, true, 1,
                    "Nếu mới chơi cây hoặc ít thời gian chăm, bạn nên chọn cây chịu hạn, chịu bóng và có độ khó chăm sóc "
                    + "thấp; hạn chế tưới nhiều vì đa số cây chết là do tưới quá tay.",
                    " Các mẫu bên dưới là gợi ý từ cửa hàng:",
                    " Hiện mình chưa tìm thấy mẫu phù hợp trong cửa hàng, bạn vào mục Sản phẩm và lọc theo độ khó chăm sóc "
                    + "nhé."));

    private static final String[] CHEAP_PHRASES = {"giá rẻ", "rẻ nhất", "giá thấp", "tiết kiệm", "bình dân", "giá mềm"};

    private static final String GREETING_REPLY = "Xin chào! Mình là Trợ lý Nghệ nhân của Plants_Shop 🌿. Bạn có thể hỏi mình "
            + "về cây để bàn ít nắng, cây phong thủy, cách xử lý cây vàng lá hay chính sách giao hàng – đổi trả nhé!";
    private static final String THANKS_REPLY = "Rất vui được giúp bạn! Cần chọn thêm cây hay hỏi cách chăm sóc, cứ nhắn mình nhé 🌿";
    private static final String HELP_REPLY = "Mình chưa hiểu rõ câu hỏi lắm 🌿. Bạn có thể hỏi mình về: chọn cây để bàn ít nắng, "
            + "cây phong thủy, cách xử lý cây vàng lá hoặc úng rễ, cách tưới và bón phân, hay chính sách giao hàng – đổi trả nhé!";
    private static final String NO_CATALOG_REPLY = "Hiện mình chưa tải được danh sách sản phẩm của cửa hàng, "
            + "bạn thử lại sau giây lát nhé. Nếu cần gấp, hãy gọi " + HOTLINE + ".";

    private static final String[] GREET_WORDS = {"chào", "hello", "helo", "hi", "hey", "alo"};
    private static final String[] THANKS_PHRASES = {"cảm ơn", "cám ơn", "thanks", "thank you", "thank"};

    private static final Pattern BUDGET = Pattern.compile(
            "(?:duoi|khong qua|toi da|ngan sach|tam|khoang|<=?)\\s*(\\d+(?:[.,]\\d+)?)\\s*"
            + "(k|nghin|ngan|tr|trieu|cu|d|vnd|dong)?\\b");

    // ------------------------------------------------------------------ API chính

    public static Result advise(String message, List<Product> catalog) {
        String msg = message == null ? "" : message.trim();
        List<Product> cat = catalog == null ? List.of() : catalog;

        boolean plain = !ProductMatcher.hasAccents(msg);
        String q = ProductMatcher.fold(msg, plain);
        List<String> tokens = ProductMatcher.contentTokens(q, plain);
        long maxPrice = parseBudget(msg);

        // 1. Chào hỏi / cảm ơn
        if (tokens.isEmpty() && containsAny(q, GREET_WORDS, plain) && wordCount(q) <= 6) {
            return new Result(GREETING_REPLY, List.of());
        }
        if (containsAny(q, THANKS_PHRASES, plain) && wordCount(q) <= 6) {
            return new Result(THANKS_REPLY, List.of());
        }

        // 2. Chính sách + bệnh cây
        Rule r = firstMatch(FIRST_RULES, q, plain);
        if (r != null) {
            return respond(r, msg, cat, maxPrice);
        }

        // 3. Khách nhắc đúng tên một loại cây -> trả thông tin thật từ CSDL
        List<ProductMatcher.Match> ranked = ProductMatcher.rank(msg, List.of(), true, cat, 2);
        if (!ranked.isEmpty() && ranked.get(0).nameHit) {
            return new Result(describe(ranked.get(0).product), toCards(ranked, 0));
        }

        // 4. Nhu cầu: phân bón, tưới nước, cây để bàn, phong thủy, dễ chăm
        r = firstMatch(SECOND_RULES, q, plain);
        if (r != null) {
            return respond(r, msg, cat, maxPrice);
        }

        // 5. Hỏi theo ngân sách / giá rẻ
        boolean cheap = containsAny(q, CHEAP_PHRASES, plain);
        if (cat.isEmpty() && (maxPrice > 0 || cheap)) {
            return new Result(NO_CATALOG_REPLY, List.of());
        }
        if (maxPrice > 0 || cheap) {
            List<Product> cards = ranked.isEmpty() ? List.of() : filterByPrice(toCards(ranked, 0), maxPrice);
            if (cards.isEmpty()) {
                cards = budgetPool(cat, maxPrice);
            }
            return new Result(budgetReply(cards, cat, maxPrice), cards);
        }

        // 6. Tìm theo từ khoá thông thường
        if (!ranked.isEmpty()) {
            List<Product> cards = toCards(ranked, 0);
            return new Result("Mình tìm thấy " + names(cards) + " phù hợp với yêu cầu của bạn. "
                    + "Bạn bấm vào thẻ bên dưới để xem ánh sáng, cách tưới và giá chi tiết nhé!", cards);
        }
        return new Result(HELP_REPLY, List.of());
    }

    // ------------------------------------------------------------------ xử lý từng luật

    private static Result respond(Rule r, String msg, List<Product> cat, long maxPrice) {
        List<Product> cards = List.of();
        if (r.expand().length > 0) {
            if (cat.isEmpty()) {
                return new Result(NO_CATALOG_REPLY, List.of());
            }
            List<ProductMatcher.Match> m = ProductMatcher.rank(msg, List.of(r.expand()), r.useTokens(), cat, r.minScore());
            cards = toCards(m, maxPrice);
        }
        StringBuilder reply = new StringBuilder(r.base());
        if (r.expand().length > 0) {
            reply.append(cards.isEmpty() ? r.noneSuffix() : r.foundSuffix());
        }
        if (maxPrice > 0 && r.expand().length > 0) {
            reply.append(cards.isEmpty()
                    ? " Tuy nhiên chưa có mẫu nào dưới " + money(maxPrice) + " phù hợp."
                    : " Mình đã lọc theo mức giá dưới " + money(maxPrice) + ".");
        }
        return new Result(reply.toString(), cards);
    }

    /** Tóm tắt một sản phẩm bằng đúng dữ liệu trong CSDL (không bịa). */
    private static String describe(Product p) {
        StringBuilder sb = new StringBuilder();
        sb.append(p.getName()).append(" hiện có giá ").append(money((long) p.getPrice()));
        if (p.getOldPrice() > p.getPrice()) {
            sb.append(" (giá cũ ").append(money((long) p.getOldPrice())).append(")");
        }
        sb.append(ProductMatcher.inStock(p) ? ", còn hàng." : ", hiện đã hết hàng.");
        appendFact(sb, "Ánh sáng", p.getLightLevel());
        appendFact(sb, "Tưới nước", p.getWaterFrequency());
        appendFact(sb, "Độ khó chăm sóc", p.getCareDifficulty());
        String guide = clip(p.getCareGuide(), 200);
        if (!guide.isEmpty()) {
            sb.append(" Mẹo chăm sóc: ").append(guide);
        }
        return sb.toString();
    }

    private static void appendFact(StringBuilder sb, String label, String value) {
        if (value != null && !value.isBlank()) {
            String v = value.trim();
            sb.append(' ').append(label).append(": ").append(v).append(v.endsWith(".") ? "" : ".");
        }
    }

    private static String budgetReply(List<Product> cards, List<Product> cat, long maxPrice) {
        if (!cards.isEmpty()) {
            return (maxPrice > 0 ? "Trong tầm giá dưới " + money(maxPrice) + ", " : "Về giá mềm, ")
                    + "mình gợi ý " + names(cards) + ". Bạn bấm vào thẻ bên dưới để xem chi tiết nhé!";
        }
        Product cheapest = cat.stream().filter(ProductMatcher::inStock)
                .min(Comparator.comparingDouble(Product::getPrice)).orElse(null);
        if (cheapest == null) {
            return "Hiện cửa hàng chưa có sản phẩm còn hàng phù hợp, bạn gọi " + HOTLINE + " để được tư vấn nhé.";
        }
        return "Hiện chưa có sản phẩm nào dưới " + money(maxPrice) + ". Mức thấp nhất mình thấy là "
                + cheapest.getName() + " giá " + money((long) cheapest.getPrice()) + ".";
    }

    private static List<Product> budgetPool(List<Product> cat, long maxPrice) {
        Comparator<Product> order = maxPrice > 0
                ? Comparator.comparing(Product::isFeatured).reversed().thenComparingDouble(Product::getPrice)
                : Comparator.comparingDouble(Product::getPrice);
        List<Product> out = new ArrayList<>();
        cat.stream()
                .filter(ProductMatcher::inStock)
                .filter(p -> maxPrice <= 0 || p.getPrice() <= maxPrice)
                .sorted(order)
                .limit(MAX_CARDS)
                .forEach(out::add);
        return out;
    }

    // ------------------------------------------------------------------ tiện ích

    private static Rule firstMatch(List<Rule> rules, String q, boolean plain) {
        for (Rule r : rules) {
            if (containsAny(q, r.phrases(), plain, true)) {
                return r;
            }
        }
        return null;
    }

    private static boolean containsAny(String foldedQuery, String[] phrases, boolean plain) {
        return containsAny(foldedQuery, phrases, plain, false);
    }

    /**
     * @param skipAmbiguousWhenPlain khi khách gõ KHÔNG dấu, bỏ qua các cụm 1 từ quá ngắn (<= 3 ký tự) vì dễ nhầm
     * nghĩa: "sâu" -> "sau" (sau khi tưới), "bọ" -> "bo", "héo" -> "heo", "nấm" -> "nam"...
     */
    private static boolean containsAny(String foldedQuery, String[] phrases, boolean plain,
            boolean skipAmbiguousWhenPlain) {
        for (String ph : phrases) {
            String f = ProductMatcher.fold(ph, plain);
            if (skipAmbiguousWhenPlain && plain && f.indexOf(' ') < 0 && f.length() <= 3) {
                continue;
            }
            if (ProductMatcher.containsPhrase(foldedQuery, f)) {
                return true;
            }
        }
        return false;
    }

    private static int wordCount(String folded) {
        return folded.isEmpty() ? 0 : folded.split(" ").length;
    }

    private static List<Product> toCards(List<ProductMatcher.Match> ranked, long maxPrice) {
        List<Product> out = new ArrayList<>();
        for (ProductMatcher.Match m : ranked) {
            if (out.size() >= MAX_CARDS) {
                break;
            }
            if (maxPrice <= 0 || m.product.getPrice() <= maxPrice) {
                out.add(m.product);
            }
        }
        return out;
    }

    private static List<Product> filterByPrice(List<Product> in, long maxPrice) {
        if (maxPrice <= 0) {
            return in;
        }
        List<Product> out = new ArrayList<>();
        for (Product p : in) {
            if (p.getPrice() <= maxPrice) {
                out.add(p);
            }
        }
        return out;
    }

    private static String names(List<Product> products) {
        List<String> n = new ArrayList<>();
        for (Product p : products) {
            n.add(p.getName());
        }
        return String.join(", ", n);
    }

    static String money(long amount) {
        return NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(amount) + "đ";
    }

    /** Cắt gọn ở ranh giới từ, thêm "…" nếu bị cắt. */
    static String clip(String s, int max) {
        if (s == null) {
            return "";
        }
        String t = s.replaceAll("\\s+", " ").trim();
        if (t.length() <= max) {
            return t;
        }
        int cut = t.lastIndexOf(' ', max);
        return t.substring(0, cut > max / 2 ? cut : max).trim() + "…";
    }

    /**
     * Đọc ngân sách trong câu, ví dụ "dưới 200k", "tối đa 1,5 triệu", "không quá 150.000đ".
     * Không có đơn vị thì chỉ nhận số từ 1.000 trở lên (tránh nhầm "khoảng 14 ngày").
     *
     * @return số tiền (VNĐ) hoặc 0 nếu câu không nêu ngân sách
     */
    static long parseBudget(String message) {
        if (message == null) {
            return 0;
        }
        String s = ProductMatcher.stripAccents(message.toLowerCase(Locale.ROOT));
        s = s.replaceAll("(?<=\\d)[.,](?=\\d{3}(?!\\d))", ""); // 200.000 -> 200000
        Matcher m = BUDGET.matcher(s);
        if (!m.find()) {
            return 0;
        }
        double v;
        try {
            v = Double.parseDouble(m.group(1).replace(',', '.'));
        } catch (NumberFormatException e) {
            return 0;
        }
        String unit = m.group(2) == null ? "" : m.group(2);
        double vnd;
        switch (unit) {
            case "k":
            case "nghin":
            case "ngan":
                vnd = v * 1_000;
                break;
            case "tr":
            case "trieu":
            case "cu":
                vnd = v * 1_000_000;
                break;
            case "d":
            case "vnd":
            case "dong":
                vnd = v;
                break;
            default:
                vnd = v >= 1_000 ? v : 0;
        }
        return (vnd >= 1_000 && vnd <= 1_000_000_000L) ? Math.round(vnd) : 0;
    }
}
