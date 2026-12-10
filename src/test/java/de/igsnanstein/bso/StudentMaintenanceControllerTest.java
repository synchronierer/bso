package de.igsnanstein.bso;

import java.util.Map;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class StudentMaintenanceControllerTest {
    @Test void renamingRetainsStudentPkAndAllCoinGrants() {
        JdbcTemplate db=mock(JdbcTemplate.class);
        when(db.queryForList(contains("FROM students WHERE id=?"),eq(42L))).thenReturn(
            List.of(Map.of("first_name","Vorname","last_name","Altname",
                "class_name","9b","grade",9,"track","Ü11","student_id","DEMO42","id",42L)));
        StudentMaintenanceController c=new StudentMaintenanceController(db);
        var auth=new UsernamePasswordAuthenticationToken("test-teacher","n/a");
        var result=c.correct(42L,new StudentMaintenanceController.Correction("Vorname","Neuname","09B"),auth);
        assertEquals(true,result.get("changed"));
        verify(db).update(startsWith("UPDATE students"),eq("Vorname"),eq("Neuname"),eq("9b"),eq(42L));
        verify(db).update(contains("UPDATE certificates SET status"),eq(42L));
        verify(db,never()).update(startsWith("DELETE"),any(Object[].class));
        verify(db,never()).update(contains("UPDATE coin_grants"),any(Object[].class));
    }
}
