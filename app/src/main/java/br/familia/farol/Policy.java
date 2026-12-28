package br.familia.farol;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Regras locais puras. Índices 0 a 3 para conversas, 4 a 12 para mídia.
 *  0 = permitido, 1 = app inteiro, 2 = indicações de idade e títulos visíveis. */
public final class Policy {
    public static final String DEFAULTS = "1111222222222";
    private static final String AGE = "(?:1[0-9]|2[01]|[1-9])";
    private static final Pattern RATING = Pattern.compile(
        "(?<![\\p{L}\\p{N}])(?:" +
        AGE + "\\s*\\+(?!\\d)|\\+\\s*" + AGE + "(?!\\d)|" +
        "(?:classificacao(?: indicativa| etaria)?|faixa etaria|idade minima|indicado para|recomendado para|a partir de|maiores de|menores de|para maiores de|idade|rated|ages?)\\s*[:\\-]?\\s*" +
        AGE + "(?!\\d)|" + AGE + "\\s*anos(?: de idade)?\\s*(?:ou mais|em diante|ou acima)" +
        "|(?:a|pg[- ]?)" + AGE + "(?![\\p{L}\\p{N}]))");
    private static final Pattern SIMPLE = Pattern.compile("^\\[?"+AGE+"\\s*anos\\]?$");
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern SPACE = Pattern.compile("\\s+");
    private static final Pattern SEPARATORS = Pattern.compile("[^\\p{L}\\p{N}]+");
    public static final int DEFAULT_AGE = 12;
    private final int age;
    private static final Pattern NUM = Pattern.compile("[0-9]+");
    private final String modes;
    private final String[] words;

    public Policy(String raw, String extra) { this(raw, extra, DEFAULT_AGE); }
    public Policy(String raw, String extra, int threshold) {
        age = threshold >= 1 && threshold <= 18 ? threshold : DEFAULT_AGE;
        modes = valid(raw) ? raw : DEFAULTS;
        words = extra.split("\n");
        for (int i = 0; i < words.length; i++) words[i] = key(norm(words[i]));
    }
    public static boolean valid(String raw) {
        return raw != null && raw.matches("[01]{4}[012]{9}");
    }
    public static int group(String p) {
        if ("com.whatsapp".equals(p) || "com.whatsapp.w4b".equals(p)) return 0;
        if ("org.telegram.messenger".equals(p) || "org.telegram.messenger.web".equals(p)
                || "org.thunderdog.challegram".equals(p)) return 1;
        if ("com.discord".equals(p)) return 2;
        if ("com.google.android.apps.messaging".equals(p) || "com.samsung.android.messaging".equals(p)
                || "com.android.mms".equals(p) || "com.android.messaging".equals(p)) return 3;
        if ("com.google.android.youtube".equals(p)) return 4;
        if ("com.play_animes_tv.appclient".equals(p)) return 5;
        if ("com.roblox.client".equals(p)) return 6;
        if ("com.netflix.mediaclient".equals(p)) return 7;
        if ("com.amazon.avod.thirdpartyclient".equals(p)) return 8;
        if ("com.disney.disneyplus".equals(p)) return 9;
        if ("com.wbd.stream".equals(p)) return 10;
        if ("com.crunchyroll.crunchyroid".equals(p)) return 11;
        if ("com.globo.globotv".equals(p)) return 12;
        return -1;
    }
    public static boolean validTime(String t) {
        return "-".equals(t) || (t.matches("([01][0-9]|2[0-3]):[0-5][0-9]-([01][0-9]|2[0-3]):[0-5][0-9]")
            && !t.substring(0,5).equals(t.substring(6)));
    }
    public static boolean paused(String t, int now) {
        if (t.length() != 11) return false;
        int a = 60 * Integer.parseInt(t.substring(0,2)) + Integer.parseInt(t.substring(3,5));
        int b = 60 * Integer.parseInt(t.substring(6,8)) + Integer.parseInt(t.substring(9));
        return a < b ? now >= a && now < b : now >= a || now < b;
    }
    public static String forApp(String rules, int group) {
        StringBuilder selected = new StringBuilder();
        for (String line : rules.split("\n")) {
            if (line.startsWith("*|") || line.startsWith(group+"|")) {
                selected.append(line.substring(line.indexOf('|')+1)).append('\n');
            }
        }
        return selected.toString();
    }
    public int mode(String p) {
        int i = group(p);
        return i < 0 ? 0 : modes.charAt(i) - '0';
    }
    private static String norm(String s) {
        String decomposed = Normalizer.normalize(s, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
        return SPACE.matcher(MARKS.matcher(decomposed).replaceAll("")).replaceAll(" ").trim();
    }
    private static String key(String s) {
        return SEPARATORS.matcher(s).replaceAll(" ").trim();
    }
    private static final Pattern RATING_ID = Pattern.compile(
        ".*(?:age_?rating|content_?rating|maturity|age_?limit|age_?badge|parental_?rating|classificacao_?etaria|classificacao_?indicativa|age_?classification).*",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern BADGE = Pattern.compile("^"+AGE+"$");
    private static final Pattern PRIVATE_AREA = Pattern.compile(
        ".*(?:chat_|_chat|comment_|_comment|message_|_message|password|credit_card|billing|checkout|login_field).*",
        Pattern.CASE_INSENSITIVE);
    public static boolean privateArea(String id) {
        return id != null && PRIVATE_AREA.matcher(id).matches();
    }
    private boolean exceeds(String matched) {
        java.util.regex.Matcher number = NUM.matcher(matched);
        return number.find() && Integer.parseInt(number.group()) >= age;
    }
    public boolean restricted(CharSequence text, String id) {
        if (text != null && text.length() <= 6 && id != null && RATING_ID.matcher(id).matches()
                && BADGE.matcher(text.toString().trim()).matches() && exceeds(text.toString())) return true;
        return restricted(text);
    }
    public boolean restricted(CharSequence text) {
        if (text == null || text.length() < 2 || text.length() > 1600) return false;
        String t = norm(text.toString());
        java.util.regex.Matcher labels = RATING.matcher(t);
        while (labels.find()) {
            if (exceeds(labels.group())) return true;
        }
        if (SIMPLE.matcher(t).matches() && exceeds(t)) return true;
        String padded = " " + key(t) + " ";
        for (String w : words) {
            if (w.length() >= 2 && padded.contains(" " + w + " ")) return true;
        }
        return false;
    }
}
