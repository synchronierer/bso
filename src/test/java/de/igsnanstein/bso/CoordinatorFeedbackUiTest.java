package de.igsnanstein.bso;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CoordinatorFeedbackUiTest {
    @Test void correctionAndClassReportAreDiscoverableFromStartPage() throws Exception {
        try(var stream=getClass().getClassLoader().getResourceAsStream("static/index.html")){
            assertNotNull(stream);
            String html=new String(stream.readAllBytes(),StandardCharsets.UTF_8);
            assertTrue(html.contains("id=\"coinCorrections\""));
            assertTrue(html.contains("id=\"correctionSubmit\""));
            assertTrue(html.contains("id=\"correctionEvent\""));
            assertTrue(html.contains("id=\"coinReport\""));
            assertTrue(html.contains("id=\"coinReportPdf\""));
            assertTrue(html.contains("/api/roster/class/"));
            assertTrue(html.contains("/api/coin-grants/revoke") ||
                html.contains("coin-grants/revoke"));
            assertTrue(html.contains("auch wenn sie"));
        }
    }
}
