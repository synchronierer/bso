package de.igsnanstein.bso;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ClassNamesTest {
    @Test void newEntryAndImportsPreserveEdoosysClassIdentifier() {
        assertEquals("09B",ClassNames.normalize("09B"));
        assertEquals("09b",ClassNames.normalize(" 09b "));
        assertEquals("9B",ClassNames.normalize("9B"));
        assertEquals("9b",ClassNames.normalize("9b"));
        assertEquals("010A",ClassNames.normalize("010A"));
        assertEquals("MSS 12",ClassNames.normalize(" MSS 12 "));
    }

    @Test void correctionPreservesLeadingZeroAndCase() {
        assertEquals("09B",ClassNames.normalizeForCorrection("09B"));
        assertEquals("09b",ClassNames.normalizeForCorrection(" 09b "));
        assertEquals("9B",ClassNames.normalizeForCorrection("9B"));
        assertEquals("9b",ClassNames.normalizeForCorrection("9b"));
        assertEquals("010A",ClassNames.normalizeForCorrection("010A"));
    }

    @Test void blankClassIdentifiersRemainInvalidInputValues() {
        assertEquals("",ClassNames.normalize(null));
        assertEquals("",ClassNames.normalize(" "));
        assertEquals("",ClassNames.normalizeForCorrection(null));
    }
}
