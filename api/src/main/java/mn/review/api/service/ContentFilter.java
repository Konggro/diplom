package mn.review.api.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** ContentFilter: чөлөөт бичвэрийг нийтлэхээс өмнө хувийн мэдээлэл, хориотой үгээр шалгана. */
public final class ContentFilter {
    public record Result(boolean ok, List<String> reasons, List<String> matches) {
        public String describe() {
            return "Автомат шүүлтүүр: " + String.join(", ", reasons) + " (" + String.join(", ", matches) + ")";
        }
    }

    private record Rule(String reason, Pattern pattern) {
    }

    private static final String CYR = "А-ЯЁӨҮа-яёөү";
    private static final List<Rule> RULES = List.of(
            new Rule("Утасны дугаар", Pattern.compile("(?<!\\d)(?:\\+?976[\\s-]?)?[6-9]\\d{3}[\\s-]?\\d{4}(?!\\d)")),
            new Rule("И-мэйл хаяг", Pattern.compile("[\\w.+-]+@[\\w-]+\\.[\\w.-]+")),
            new Rule("Регистрийн дугаар", Pattern.compile("(?<![" + CYR + "])[" + CYR + "]{2}\\s?\\d{8}(?!\\d)")));
    private static final String WORD_CHARS = "A-Za-z" + CYR + "0-9";

    private ContentFilter() {
    }

    public static Result check(String text, List<String> bannedWords) {
        Set<String> reasons = new LinkedHashSet<>();
        List<String> matches = new ArrayList<>();
        for (Rule rule : RULES) {
            Matcher m = rule.pattern().matcher(text);
            while (m.find()) {
                reasons.add(rule.reason());
                matches.add(m.group());
            }
        }
        String lower = text.toLowerCase(Locale.ROOT);
        for (String raw : bannedWords) {
            String w = raw.trim().toLowerCase(Locale.ROOT);
            if (w.isEmpty()) continue;
            Matcher m = Pattern.compile("(?<![" + WORD_CHARS + "])" + Pattern.quote(w), Pattern.UNICODE_CASE).matcher(lower);
            if (m.find()) {
                reasons.add("Хориотой үг");
                matches.add(m.group());
            }
        }
        return new Result(reasons.isEmpty(), List.copyOf(reasons), matches);
    }

    public static Result checkAll(List<String> texts, List<String> bannedWords) {
        return check(String.join("\n", texts.stream().filter(Objects::nonNull).filter(s -> !s.isBlank()).toList()), bannedWords);
    }
}
