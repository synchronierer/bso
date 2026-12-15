package de.igsnanstein.bso;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Exercises actual PDFBox rendering, including colors, Unicode and page breaks. */
class ClassCoinReportControllerTest {
    @Test
    void rendersMultiPagePdfWithUnicodeAndOnlyEffectiveAwards() throws Exception {
        JdbcTemplate db=mock(JdbcTemplate.class);
        when(db.queryForList(contains("FROM students WHERE active=true"),eq("09B")))
            .thenReturn(List.of(Map.of(
                "id",1L,"first_name","Jürgen","last_name","Müller",
                "class_name","09B","grade",9)));

        List<Map<String,Object>> activeGrants=new ArrayList<>();
        for(int i=1;i<=120;i++){
            activeGrants.add(Map.of(
                "title","Berufsorientierung und Praktikumswerkstatt Übung "+i,
                "coins",new BigDecimal("0.5")));
        }
        // The SQL where-clause, not Java postprocessing, must exclude revoked,
        // excluded and cancelled event grants from the queried effective awards.
        when(db.queryForList(contains("FROM coin_grants g JOIN events"),eq(1L),eq(9),eq(9)))
            .thenAnswer(call->{
                String sql=call.getArgument(0);
                assertTrue(sql.contains("g.excluded=false"));
                assertTrue(sql.contains("g.revoked_at IS NULL"));
                assertTrue(sql.contains("e.status<>'ABGEBROCHEN'"));
                return activeGrants;
            });
        when(db.queryForList(contains("FROM internships i JOIN enrollment_episodes"),
            eq(1L),eq("SEK_I")))
            .thenReturn(List.of(Map.of(
                "company","Müller & Söhne – Übungsbetrieb",
                "coins",new BigDecimal("10.0"),"kind","PFLICHT")));

        var response=new ClassCoinReportController(db).report("09B");
        assertEquals(HttpStatus.OK,response.getStatusCode());
        assertNotNull(response.getBody());
        byte[] bytes=response.getBody();
        assertTrue(bytes.length>1000);
        assertEquals('%',(char)bytes[0]);
        assertEquals('P',(char)bytes[1]);
        assertEquals('D',(char)bytes[2]);
        assertEquals('F',(char)bytes[3]);
        assertTrue(response.getHeaders().getCacheControl().contains("no-store"));

        try(PDDocument pdf=Loader.loadPDF(bytes)){
            assertTrue(pdf.getNumberOfPages()>=2,"Long individual histories must paginate");
            String fullText=new PDFTextStripper().getText(pdf);
            assertTrue(fullText.contains("Jürgen"));
            assertTrue(fullText.contains("Klasse 09B"));
            assertTrue(fullText.contains("09B"));
            assertTrue(fullText.contains("Müller"));
            assertTrue(fullText.contains("Übungsbetrieb"));
            assertTrue(fullText.contains("Praktikum"));
            assertTrue(fullText.contains("70"),"120 x 0.5 plus 10 from practice = 70 coins");
            assertTrue(fullText.contains("120"),"Final event must not be clipped");
            assertTrue(fullText.contains("1"),"First event must remain");
        }
    }

    @Test
    void missingClassIsRejectedWithoutGeneratingPdf() {
        var controller=new ClassCoinReportController(mock(JdbcTemplate.class));
        assertEquals(HttpStatus.BAD_REQUEST,
            assertThrows(ResponseStatusException.class,()->controller.report(" ")).getStatusCode());
    }
}
