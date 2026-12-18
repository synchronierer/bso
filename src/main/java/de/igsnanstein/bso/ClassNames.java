package de.igsnanstein.bso;

/**
 * Preserve the official Edoosys class identifier as entered.
 * "09B", "9B" and "9b" must not be silently rewritten:
 * they are distinct stored labels even when a class search ignores case.
 */
public final class ClassNames {
    private ClassNames() {}

    /** Only trim surrounding whitespace; retain leading zeros and capitalization. */
    public static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    /** Corrections follow exactly the same format-preserving rule as new entries/imports. */
    public static String normalizeForCorrection(String value) {
        return normalize(value);
    }
}
