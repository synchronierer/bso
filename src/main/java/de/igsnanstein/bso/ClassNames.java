package de.igsnanstein.bso;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Normalize everyday spellings like 09B / 9 b to the same class 9b. */
public final class ClassNames {
    private static final Pattern SIMPLE=Pattern.compile("^0*([0-9]{1,2})\\s*([A-Za-z])$");
    private ClassNames() {}
    /**
     * An explicit class correction must respect the spelling the teacher entered.
     * In particular, changing 9b to 9B is an actual requested change. Only
     * insignificant leading zeros/whitespace are removed.
     */
    public static String normalizeForCorrection(String value) {
        if(value==null) return "";
        String trimmed=value.trim();
        Matcher matcher=SIMPLE.matcher(trimmed);
        if(matcher.matches())
            return Integer.parseInt(matcher.group(1))+matcher.group(2);
        return trimmed;
    }

    public static String normalize(String value) {
        if(value==null) return "";
        String trimmed=value.trim();
        Matcher matcher=SIMPLE.matcher(trimmed);
        if(matcher.matches())
            return Integer.parseInt(matcher.group(1))+matcher.group(2).toLowerCase(Locale.ROOT);
        return trimmed;
    }
}
