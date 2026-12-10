package de.igsnanstein.bso;

import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CoinGrantCorrectionControllerTest {
    @Test void revokesButDoesNotDeleteAndMarksCertificateForReview() {
        JdbcTemplate db=mock(JdbcTemplate.class);
        when(db.queryForList(contains("FROM coin_grants g WHERE g.id=?"),eq(12L))).thenReturn(
            List.of(new HashMap<>(Map.of("id",12L,"coins",new BigDecimal("2.0"),
                "student_pk",50L,"event_id",3L,"excluded",false))));
        when(db.update(contains("UPDATE coin_grants SET revoked_at"),any(Object[].class))).thenReturn(1);
        var auth=new UsernamePasswordAuthenticationToken("tester","n/a");
        var result=new CoinGrantCorrectionController(db).revoke(
            new CoinGrantCorrectionController.Revoke(List.of(12L),"Falsche Veranstaltung"),auth);
        assertEquals(1,result.get("count"));
        assertEquals(new BigDecimal("2.0"),result.get("coins"));
        verify(db).update(contains("UPDATE certificates SET status"),eq(50L));
        verify(db,never()).update(startsWith("DELETE"),any(Object[].class));
    }

    @Test void duplicateSelectionsAreRejected(){
        var controller=new CoinGrantCorrectionController(mock(JdbcTemplate.class));
        assertThrows(ResponseStatusException.class,()->controller.revoke(
            new CoinGrantCorrectionController.Revoke(List.of(1L,1L),"Falsche Auswahl"),
            new UsernamePasswordAuthenticationToken("tester","n/a")));
    }
}
