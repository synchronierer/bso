package de.igsnanstein.bso;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConsultationUiTest {
    @Test void counsellingHasIndependentDatedFormAndVisibleHistory() throws Exception {
        try(var stream=getClass().getClassLoader().getResourceAsStream("static/index.html")){
            assertNotNull(stream);
            String html=new String(stream.readAllBytes(),StandardCharsets.UTF_8);
            assertTrue(html.contains("id=\"consultations\""));
            assertTrue(html.contains("id=\"consultationForm\""));
            assertTrue(html.contains("id=\"consultationStudent\""));
            assertTrue(html.contains("id=\"consultationDate\""));
            assertTrue(html.contains("type=\"date\""));
            assertTrue(html.contains("value=\"SCHOOL_OFFICE\""));
            assertTrue(html.contains("value=\"AGENCY\""));
            assertTrue(html.contains("value=\"JOBFUX\""));
            assertTrue(html.contains("0,5 Münzen"));
            assertTrue(html.contains("id=\"consultationRows\""));
            assertTrue(html.contains("consultations/'+encodeURIComponent(item.id)+'/revoke"));
        }
    }
}
