package mn.review.api.common;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Сонголтын жагсаалтууд (салбар, байршил, ангилал). Клиент тал /api/meta-аас уншина. */
public final class Catalog {
    private Catalog() {
    }

    public static final List<String> INDUSTRIES = List.of("Мэдээллийн технологи", "Банк, санхүү", "Уул уурхай", "Худалдаа",
            "Барилга", "Үйлдвэрлэл", "Боловсрол", "Эрүүл мэнд", "Харилцаа холбоо", "Тээвэр, логистик",
            "Зочид буудал, хоол үйлчилгээ", "Төрийн байгууллага", "Бусад");

    public static final List<String> LOCATIONS = List.of("Улаанбаатар", "Дархан-Уул", "Орхон", "Өмнөговь", "Сэлэнгэ", "Төв",
            "Хэнтий", "Дорнод", "Дорноговь", "Говь-Алтай", "Ховд", "Увс", "Баян-Өлгий", "Завхан", "Хөвсгөл", "Булган",
            "Архангай", "Өвөрхангай", "Баянхонгор", "Дундговь", "Сүхбаатар", "Говьсүмбэр");

    public static final List<String> COMPANY_SIZES = List.of("1–10", "11–50", "51–200", "201–1000", "1000+");

    public static final List<String> JOB_CATEGORIES = List.of("Програм хангамжийн инженер", "Инженер, техникч",
            "Нягтлан бодогч, санхүү", "Борлуулалт", "Маркетинг", "Хүний нөөц", "Захиргаа, оффис", "Менежер, удирдлага",
            "Дизайнер", "Харилцагчийн үйлчилгээ", "Худалдагч, кассчин", "Жолооч, тээвэр", "Үйлдвэрийн ажилтан", "Багш",
            "Эмч, сувилагч", "Дадлагажигч", "Бусад");

    public static final List<String> EXPERIENCE_RANGES = List.of("1 жилээс бага", "1–3 жил", "3–5 жил", "5–10 жил", "10-аас дээш жил");

    public static final int MAX_SALARY = 100_000_000;

    private static final Map<Character, String> TRANSLIT = Map.ofEntries(
            Map.entry('а', "a"), Map.entry('б', "b"), Map.entry('в', "v"), Map.entry('г', "g"), Map.entry('д', "d"),
            Map.entry('е', "e"), Map.entry('ё', "yo"), Map.entry('ж', "j"), Map.entry('з', "z"), Map.entry('и', "i"),
            Map.entry('й', "i"), Map.entry('к', "k"), Map.entry('л', "l"), Map.entry('м', "m"), Map.entry('н', "n"),
            Map.entry('о', "o"), Map.entry('ө', "u"), Map.entry('п', "p"), Map.entry('р', "r"), Map.entry('с', "s"),
            Map.entry('т', "t"), Map.entry('у', "u"), Map.entry('ү', "u"), Map.entry('ф', "f"), Map.entry('х', "kh"),
            Map.entry('ц', "ts"), Map.entry('ч', "ch"), Map.entry('ш', "sh"), Map.entry('щ', "sh"), Map.entry('ъ', ""),
            Map.entry('ы', "y"), Map.entry('ь', ""), Map.entry('э', "e"), Map.entry('ю', "yu"), Map.entry('я', "ya"));

    /** Байгууллагын нэрээс URL-д ашиглах латин үсэгтэй slug үүсгэнэ. */
    public static String slugify(String name) {
        String s = name.toLowerCase(Locale.ROOT).replaceAll("ххк|хк|төк", "").trim();
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) b.append(TRANSLIT.getOrDefault(ch, String.valueOf(ch)));
        return Normalizer.normalize(b.toString(), Normalizer.Form.NFKD)
                .replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }

    public static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    public static String blankToNull(String s) {
        String t = trim(s);
        return t.isEmpty() ? null : t;
    }

    public static boolean isWebsite(String s) {
        return s.matches("^https?://\\S+\\.\\S+$");
    }
}
