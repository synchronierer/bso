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
        var result=c.correct(42L,new StudentMaintenanceController.Correction("Vorname","Neuname","9b"),auth);
        assertEquals(true,result.get("changed"));
        verify(db).update(startsWith("UPDATE students"),eq("Vorname"),eq("Neuname"),eq("9b"),eq(42L));
        verify(db).update(contains("UPDATE certificates SET status"),eq(42L));
        verify(db,never()).update(startsWith("DELETE"),any(Object[].class));
        verify(db,never()).update(contains("UPDATE coin_grants"),any(Object[].class));
    }

    @Test void changesClassAndRecordsHistoryWithoutReassigningCoinGrants() {
        JdbcTemplate db=mock(JdbcTemplate.class);
        when(db.queryForList(contains("FROM students WHERE id=?"),eq(42L))).thenReturn(
            List.of(Map.of("first_name","Test","last_name","Pupil",
                "class_name","09B","grade",9,"track","Ü11","student_id","DEMO42","id",42L)));
        when(db.queryForList(contains("FROM enrollment_episodes"),eq(42L))).thenReturn(
            List.of(Map.of("id",123L)));
        when(db.queryForList(contains("FROM student_assignments"),eq(123L))).thenReturn(
            List.of(Map.of("id",22L,"effective_from",
                java.sql.Date.valueOf(java.time.LocalDate.now().minusDays(7)))));
        var auth=new UsernamePasswordAuthenticationToken("tester","n/a");
        new StudentMaintenanceController(db).correct(42L,
            new StudentMaintenanceController.Correction("Test","Pupil","9b"),auth);
        verify(db).update(contains("UPDATE student_assignments SET effective_until=CURRENT_DATE-1"),eq(22L));
        verify(db).update(contains("INSERT INTO student_assignments"),eq("9b"),eq("tester"),eq(123L));
        verify(db,never()).update(contains("UPDATE coin_grants"),any(Object[].class));
    }
    @Test void capitalizationOnlyClassEditIsNotTreatedAsNoChange(){
        JdbcTemplate db=mock(JdbcTemplate.class);
        when(db.queryForList(contains("FROM students WHERE id=?"),eq(42L))).thenReturn(
            List.of(Map.of("first_name","Test","last_name","Pupil",
                "class_name","9b","grade",9,"track","Ü11","student_id","DEMO42","id",42L)));
        when(db.queryForList(contains("FROM enrollment_episodes"),eq(42L))).thenReturn(
            List.of(Map.of("id",123L)));
        when(db.queryForList(contains("FROM student_assignments"),eq(123L))).thenReturn(
            List.of(Map.of("id",22L,"effective_from",
                java.sql.Date.valueOf(java.time.LocalDate.now().minusDays(7)))));
        var result=new StudentMaintenanceController(db).correct(42L,
            new StudentMaintenanceController.Correction("Test","Pupil","9B"),
            new UsernamePasswordAuthenticationToken("tester","n/a"));
        assertEquals(true,result.get("changed"));
        verify(db).update(startsWith("UPDATE students"),eq("Test"),eq("Pupil"),eq("9B"),eq(42L));
        verify(db).update(contains("INSERT INTO student_assignments"),eq("9B"),eq("tester"),eq(123L));
        verify(db,never()).update(contains("UPDATE coin_grants"),any(Object[].class));
    }

    @Test void correctionFrom9BTo09BRetainsExactlyEnteredOfficialClassAndCoins() {
        JdbcTemplate db=mock(JdbcTemplate.class);
        when(db.queryForList(contains("FROM students WHERE id=?"),eq(42L))).thenReturn(
            List.of(Map.of("first_name","Test","last_name","Pupil",
                "class_name","9B","grade",9,"track","Ü11","student_id","DEMO42","id",42L)));
        when(db.queryForList(contains("FROM enrollment_episodes"),eq(42L))).thenReturn(
            List.of(Map.of("id",123L)));
        when(db.queryForList(contains("FROM student_assignments"),eq(123L))).thenReturn(
            List.of(Map.of("id",22L,"effective_from",
                java.sql.Date.valueOf(java.time.LocalDate.now().minusDays(7)))));
        var result=new StudentMaintenanceController(db).correct(42L,
            new StudentMaintenanceController.Correction("Test","Pupil","09B"),
            new UsernamePasswordAuthenticationToken("tester","n/a"));
        assertEquals(true,result.get("changed"));
        verify(db).update(startsWith("UPDATE students"),eq("Test"),eq("Pupil"),eq("09B"),eq(42L));
        verify(db).update(contains("INSERT INTO student_assignments"),eq("09B"),eq("tester"),eq(123L));
        verify(db).update(contains("UPDATE certificates SET status"),eq(42L));
        verify(db,never()).update(contains("UPDATE coin_grants"),any(Object[].class));
        verify(db,never()).update(startsWith("DELETE"),any(Object[].class));
    }

}
