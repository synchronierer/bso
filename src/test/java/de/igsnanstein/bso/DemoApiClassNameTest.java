package de.igsnanstein.bso;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DemoApiClassNameTest {
    @Test void newStudentPreservesOfficialEdoosysClass09B() {
        JdbcTemplate db=mock(JdbcTemplate.class);
        var api=new DemoApi(db);
        var response=api.addStudent(new DemoApi.Student(
            "TEST-091","Test","Student","09B",9,"Ü11"));
        assertEquals("Schüler angelegt",response.get("message"));
        verify(db).update(startsWith("INSERT INTO students"),
            eq("TEST-091"),eq("Test"),eq("Student"),eq("09B"),eq(9),eq("Ü11"));
    }
}
