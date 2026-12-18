package de.igsnanstein.bso;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.List;
import java.util.Map;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ConsultationReportingTest {
    @Test void classPdfListsDatedConsultationsAndIncludesTheirCoins() throws Exception {
        JdbcTemplate db=mock(JdbcTemplate.class);
        when(db.queryForList(contains("FROM students WHERE active=true"),eq("09B")))
            .thenReturn(List.of(Map.of("id",1L,"first_name","Test",
                "last_name","Pupil","class_name","09B","grade",9)));
        when(db.queryForList(contains("FROM consultations c JOIN enrollment_episodes"),
            eq(1L),eq("SEK_I")))
            .thenAnswer(call->{
                String sql=call.getArgument(0);
                assertTrue(sql.contains("c.revoked_at IS NULL"));
                assertTrue(sql.contains("c.coin_block=?"));
                return List.of(
                    Map.of("occurred_on",Date.valueOf("2026-12-01"),
                        "coins",new BigDecimal("0.5"),
                        "label","Berufsberatung Schulsprechstunde"),
                    Map.of("occurred_on",Date.valueOf("2026-12-03"),
                        "coins",BigDecimal.ONE,
                        "label","Beratung Jobfux"));
            });
        var result=new ClassCoinReportController(db).report("09B");
        assertEquals(HttpStatus.OK,result.getStatusCode());
        assertNotNull(result.getBody());
        try(PDDocument pdf=Loader.loadPDF(result.getBody())){
            String contents=new PDFTextStripper().getText(pdf);
            assertTrue(contents.contains("Beratung"));
            assertTrue(contents.contains("01.12.2026"));
            assertTrue(contents.contains("03.12.2026"));
            assertTrue(contents.contains("Jobfux"));
            assertTrue(contents.contains("Schulsprechstunde"));
            assertTrue(contents.contains("1,5"),"Total includes both counselling awards");
        }
    }

    @Test void certificateStatusAddsConsultationCreditsOnTopOfEventsAndInternships() {
        JdbcTemplate db=mock(JdbcTemplate.class);
        when(db.queryForMap(contains("FROM students WHERE id=?"),eq(1L)))
            .thenReturn(Map.of("id",1L,"student_id","TEST-01","first_name","Test",
                "last_name","Pupil","class_name","09B","grade",9,"track","S1"));
        when(db.queryForObject(contains("FROM coin_grants g"),eq(BigDecimal.class),
            any(Object[].class))).thenReturn(new BigDecimal("5.0"));
        when(db.queryForObject(contains("FROM internships i"),eq(BigDecimal.class),
            any(Object[].class))).thenReturn(new BigDecimal("10.0"));
        when(db.queryForObject(contains("FROM consultations c"),eq(BigDecimal.class),
            any(Object[].class))).thenAnswer(call->{
                String sql=call.getArgument(0);
                assertTrue(sql.contains("c.revoked_at IS NULL"));
                assertTrue(sql.contains("c.occurred_on<=?"));
                assertEquals("SEK_I",call.getArgument(6));
                return new BigDecimal("1.5");
            });
        var result=new CertificateController(db,mock(CertificateService.class))
            .status(1L,"2026-12-18");
        assertEquals(new BigDecimal("16.5"),result.get("coins"));
        assertEquals("SUCCESS",result.get("level"));
        assertEquals("6.5",result.get("nextDistance").toString());
    }
}
