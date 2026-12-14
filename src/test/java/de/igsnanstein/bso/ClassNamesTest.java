package de.igsnanstein.bso;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ClassNamesTest {
    @Test void normalizesSimpleClassSpellings() {
        assertEquals("9b",ClassNames.normalize("09B"));
        assertEquals("9b",ClassNames.normalize("9 b"));
        assertEquals("10a",ClassNames.normalize("010A"));
        assertEquals("9b",ClassNames.normalize("9b"));
        assertEquals("MSS 12",ClassNames.normalize(" MSS 12 "));
    }
    @Test void correctionPreservesRequestedCase() {
        assertEquals("9B",ClassNames.normalizeForCorrection("09B"));
        assertEquals("9B",ClassNames.normalizeForCorrection("9B"));
        assertEquals("9b",ClassNames.normalizeForCorrection("9b"));
        assertEquals("10A",ClassNames.normalizeForCorrection("010A"));
    }

}
