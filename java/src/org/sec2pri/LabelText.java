package org.sec2pri;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Normalises name and synonym text from the upstream databases, and lists problems it cannot fix.
 *
 * <p>normalize() only makes changes that keep the meaning of a name (in SEMAPV terms: blank
 * normalisation and regex replacement/removal):
 * <ol>
 *   <li>decode HTML entities, e.g. "16&amp;alpha;-hydroxyprednisolone" -> "16α-hydroxyprednisolone",
 *       "(&amp;#177;)-Isocyclopenine" -> "(±)-Isocyclopenine";</li>
 *   <li>remove simple formatting tags, e.g. "&lt;i&gt;para&lt;/i&gt;-hydroxyatorvastatin" -> "para-hydroxyatorvastatin";
 *       other angle-bracket text, such as UniProt's "H&lt;beta&gt;58 protein", is kept;</li>
 *   <li>remove zero-width characters and byte order marks, e.g. "(10E,​12Z)-9-HODE" -> "(10E,12Z)-9-HODE";</li>
 *   <li>turn every run of whitespace (including non-breaking spaces, tabs and line breaks) into one
 *       space, and trim, e.g. "Estetrol " -> "Estetrol", "Verapamil  metabolite" -> "Verapamil metabolite".</li>
 * </ol>
 * Letter case is never changed.
 *
 * <p>issues() reports problems that need the upstream source to fix, so the label is kept as it is.
 */
public final class LabelText {
    static final String UNBALANCED_BRACKETS = "unbalanced_brackets";
    static final String NON_LATIN_SCRIPT = "non_latin_script";
    static final String UNKNOWN_HTML_ENTITY = "unknown_html_entity";

    private static final Pattern ENTITY = Pattern.compile("&(#[0-9]+|#[xX][0-9a-fA-F]+|[A-Za-z][A-Za-z0-9]*);");
    private static final Pattern FORMAT_TAG =
        Pattern.compile("</?(?:i|em|b|u|small|sub|sup|span|nowiki)(?:\\s[^<>]*)?/?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern ZERO_WIDTH = Pattern.compile("[\\u200B\\u200C\\u200D\\u2060\\uFEFF]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s\\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000]+");

    /** Named HTML entities found in the sources' names (all Greek letters, plus common symbols). */
    private static final Map<String, String> NAMED = new HashMap<>();
    static {
        String[] greek = {"alpha", "beta", "gamma", "delta", "epsilon", "zeta", "eta", "theta", "iota", "kappa",
            "lambda", "mu", "nu", "xi", "omicron", "pi", "rho", "sigma", "tau", "upsilon", "phi", "chi", "psi", "omega"};
        for (int i = 0, lower = 0x03B1, upper = 0x0391; i < greek.length; i++, lower++, upper++) {
            if (lower == 0x03C2) lower++;  // skip final sigma (ς) between rho and sigma
            if (upper == 0x03A2) upper++;  // no capital final sigma
            NAMED.put(greek[i], new String(Character.toChars(lower)));
            NAMED.put(Character.toUpperCase(greek[i].charAt(0)) + greek[i].substring(1), new String(Character.toChars(upper)));
        }
        String[][] symbols = {
            {"amp", "&"}, {"lt", "<"}, {"gt", ">"}, {"quot", "\""}, {"apos", "'"}, {"nbsp", " "},
            {"ndash", "–"}, {"mdash", "—"}, {"minus", "−"}, {"plusmn", "±"}, {"times", "×"},
            {"middot", "·"}, {"deg", "°"}, {"micro", "µ"}, {"prime", "′"}, {"Prime", "″"},
            {"rarr", "→"}, {"larr", "←"}, {"harr", "↔"}, {"uarr", "↑"}, {"darr", "↓"},
            {"reg", "®"}, {"copy", "©"}, {"trade", "™"}, {"hellip", "…"},
            {"lsquo", "‘"}, {"rsquo", "’"}, {"ldquo", "“"}, {"rdquo", "”"},
            {"le", "≤"}, {"ge", "≥"}, {"ne", "≠"}, {"sup1", "¹"}, {"sup2", "²"}, {"sup3", "³"},
            {"frac12", "½"}, {"frac14", "¼"}, {"frac34", "¾"}, {"szlig", "ß"},
        };
        for (String[] s : symbols) NAMED.put(s[0], s[1]);
    }

    private LabelText() {}

    public static String normalize(String value) {
        if (value == null) return "";
        String v = decodeEntities(value);
        v = FORMAT_TAG.matcher(v).replaceAll("");
        v = ZERO_WIDTH.matcher(v).replaceAll("");
        v = WHITESPACE.matcher(v).replaceAll(" ");
        return v.trim();
    }

    /** Problems in an already normalised label that only the upstream source can fix. */
    public static List<String> issues(String label) {
        List<String> found = new ArrayList<>();
        if (label == null || label.isEmpty()) return found;
        if (count(label, '(') != count(label, ')') || count(label, '[') != count(label, ']')
                || count(label, '{') != count(label, '}')) {
            found.add(UNBALANCED_BRACKETS);  // often a truncated name
        }
        if (label.codePoints().anyMatch(LabelText::isNonLatinLetter)) {
            found.add(NON_LATIN_SCRIPT);  // e.g. Cyrillic letters that look Latin, or text in another language
        }
        if (ENTITY.matcher(label).find()) found.add(UNKNOWN_HTML_ENTITY);
        return found;
    }

    /** Letters outside the Latin and Greek scripts (Greek is normal in chemical and gene names). */
    private static boolean isNonLatinLetter(int codePoint) {
        if (!Character.isLetter(codePoint)) return false;
        Character.UnicodeScript script = Character.UnicodeScript.of(codePoint);
        return script != Character.UnicodeScript.LATIN && script != Character.UnicodeScript.GREEK
            && script != Character.UnicodeScript.COMMON && script != Character.UnicodeScript.INHERITED;
    }

    private static long count(String s, char c) {
        return s.chars().filter(x -> x == c).count();
    }

    private static String decodeEntities(String value) {
        if (value.indexOf('&') < 0) return value;
        Matcher m = ENTITY.matcher(value);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            String name = m.group(1);
            String decoded = null;
            try {
                if (name.startsWith("#x") || name.startsWith("#X")) {
                    decoded = new String(Character.toChars(Integer.parseInt(name.substring(2), 16)));
                } else if (name.startsWith("#")) {
                    decoded = new String(Character.toChars(Integer.parseInt(name.substring(1))));
                } else {
                    decoded = NAMED.get(name);
                }
            } catch (IllegalArgumentException e) {
                decoded = null;  // not a valid code point: keep the text as it is
            }
            m.appendReplacement(out, Matcher.quoteReplacement(decoded != null ? decoded : m.group()));
        }
        m.appendTail(out);
        return out.toString();
    }
}
