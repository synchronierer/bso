package de.igsnanstein.bso;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ConsultationControllerTest {
    private static final long STUDENT_PK=71L;
    private static final long EPISODE_ID=21L;
    private final UsernamePasswordAuthenticationToken actor=
        new UsernamePasswordAuthenticationToken("test-teacher","n/a");

    private JdbcTemplate eligibleStudent() {
        JdbcTemplate db=mock(JdbcTemplate.class);
        when(db.queryForList(contains("FROM students s JOIN enrollment_episodes"),
            eq(STUDENT_PK),any(LocalDate.class),any(LocalDate.class)))
            .thenReturn(List.of(Map.of("grade",9,"episodeId",EPISODE_ID)));
        return db;
    }

    @Test void allThreeTypesHaveFixedValues() {
        var controller=new ConsultationController(mock(JdbcTemplate.class));
        var options=controller.types();
        assertEquals(3,options.size());
        assertEquals("SCHOOL_OFFICE",options.get(0).get("code"));
        assertEquals(0,new BigDecimal("0.5").compareTo((BigDecimal)options.get(0).get("coins")));
        assertEquals(0,BigDecimal.ONE.compareTo((BigDecimal)options.get(1).get("coins")));
        assertEquals(0,BigDecimal.ONE.compareTo((BigDecimal)options.get(2).get("coins")));
    }

    @Test void sameTypeCanBeCreditedTwiceOnDifferentDays() {
        JdbcTemplate db=eligibleStudent();
        when(db.queryForObject(contains("INSERT INTO consultations"),eq(Long.class),
            any(Object[].class))).thenReturn(101L,102L);
        ConsultationController controller=new ConsultationController(db);
        var first=controller.book(new ConsultationController.Booking(
            STUDENT_PK,"SCHOOL_OFFICE",LocalDate.of(2026,12,1)),actor);
        var next=controller.book(new ConsultationController.Booking(
            STUDENT_PK,"SCHOOL_OFFICE",LocalDate.of(2026,12,3)),actor);
        assertEquals(101L,first.get("id"));
        assertEquals(102L,next.get("id"));
        assertEquals(new BigDecimal("0.5"),first.get("coins"));
        assertEquals(new BigDecimal("0.5"),next.get("coins"));
        verify(db,times(2)).update(startsWith("UPDATE certificates SET status"),eq(STUDENT_PK));
        verify(db,times(2)).queryForObject(contains("INSERT INTO consultations"),
            eq(Long.class),eq(STUDENT_PK),eq(EPISODE_ID),eq("SCHOOL_OFFICE"),
            any(LocalDate.class),eq(9),eq("SEK_I"),eq(new BigDecimal("0.5")),
            eq("test-teacher"));
        verify(db,never()).update(contains("UPDATE coin_grants"),any(Object[].class));
    }

    @Test void bookingRejectsFutureConversation() {
        JdbcTemplate db=mock(JdbcTemplate.class);
        var exception=assertThrows(ResponseStatusException.class,()->
            new ConsultationController(db).book(new ConsultationController.Booking(
                STUDENT_PK,"JOBFUX",LocalDate.now().plusDays(1)),actor));
        assertEquals(HttpStatus.BAD_REQUEST,exception.getStatusCode());
        verifyNoInteractions(db);
    }

    @Test void duplicateSameTypeSameDateReportsCorrectableError() {
        JdbcTemplate db=eligibleStudent();
        when(db.queryForObject(contains("INSERT INTO consultations"),eq(Long.class),
            any(Object[].class))).thenThrow(new DataIntegrityViolationException("duplicate"));
        var exception=assertThrows(ResponseStatusException.class,()->
            new ConsultationController(db).book(new ConsultationController.Booking(
                STUDENT_PK,"AGENCY",LocalDate.of(2026,12,1)),actor));
        assertEquals(HttpStatus.BAD_REQUEST,exception.getStatusCode());
        assertTrue(exception.getReason().contains("bereits gebucht"));
    }

    @Test void revocationKeepsHistoryAndRequiresReason() {
        JdbcTemplate db=mock(JdbcTemplate.class);
        Map<String,Object> existing=new HashMap<>();
        existing.put("student_pk",STUDENT_PK);
        existing.put("counseling_type","JOBFUX");
        existing.put("occurred_on",java.sql.Date.valueOf("2026-12-01"));
        existing.put("coins",BigDecimal.ONE);
        existing.put("revoked_at",null);
        when(db.queryForList(contains("FROM consultations WHERE id=? FOR UPDATE"),eq(105L)))
            .thenReturn(List.of(existing));
        when(db.update(contains("UPDATE consultations SET revoked_at"),eq("test-teacher"),
            eq("Falscher Termin"),eq(105L))).thenReturn(1);
        var result=new ConsultationController(db).revoke(105L,
            new ConsultationController.Reversal("Falscher Termin"),actor);
        assertEquals(BigDecimal.ONE,result.get("coins"));
        verify(db).update(contains("CONSULTATION_REVOKE"),any(Object[].class));
        verify(db).update(startsWith("UPDATE certificates SET status"),eq(STUDENT_PK));
        verify(db,never()).update(startsWith("DELETE FROM consultations"),any(Object[].class));
        verify(db,never()).update(contains("UPDATE coin_grants"),any(Object[].class));
    }

    @Test void rejectingUnknownKindAndEmptyReasonDoesNotWrite() {
        JdbcTemplate db=mock(JdbcTemplate.class);
        var controller=new ConsultationController(db);
        assertThrows(ResponseStatusException.class,()->
            controller.book(new ConsultationController.Booking(STUDENT_PK,"INVALID",
                LocalDate.of(2026,12,1)),actor));
        assertThrows(ResponseStatusException.class,()->
            controller.revoke(101L,new ConsultationController.Reversal("short"),actor));
        verifyNoInteractions(db);
    }
}
