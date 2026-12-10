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
}
