package de.igsnanstein.bso;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Edits personal details without changing the persistent student primary key or ledger. */
@RestController
@RequestMapping("/api/students")
public class StudentMaintenanceController {
    private final JdbcTemplate db;
    StudentMaintenanceController(JdbcTemplate db){this.db=db;}

    record Correction(String firstName,String lastName,String className) {}

    @PatchMapping("/{id}")
    @Transactional
    public Map<String,Object> correct(@PathVariable long id,@RequestBody Correction change,Authentication auth){
        if(change==null)throw bad("Änderung fehlt");
        String first=validate(change.firstName(),"Vorname",150);
        String last=validate(change.lastName(),"Nachname",150);
        String klass=validate(ClassNames.normalizeForCorrection(change.className()),"Klasse",50);
        List<Map<String,Object>> found=db.queryForList("""
            SELECT id,student_id,first_name,last_name,class_name,grade,track
            FROM students WHERE id=? AND active=true FOR UPDATE
            """,id);
        if(found.isEmpty())throw bad("Schüler nicht gefunden");
        Map<String,Object> old=found.get(0);
        if(Objects.equals(first,old.get("first_name"))&&Objects.equals(last,old.get("last_name"))
            &&Objects.equals(klass,old.get("class_name")))
            return Map.of("message","Keine Änderungen","studentPk",id,"changed",false);
        db.update("""
            UPDATE students SET first_name=?,last_name=?,class_name=?,version=version+1
            WHERE id=? AND active=true
            """,first,last,klass,id);
        if(!klass.equals(old.get("class_name"))) updateClassHistory(id,klass,auth.getName());
        // Prior versions remain immutable. A corrected name requires a new certificate version.
        db.update("UPDATE certificates SET status='PRUEFUNG_ERFORDERLICH' WHERE student_pk=?",id);
        db.update("""
            INSERT INTO audit_events(actor,action,object_type,object_id,before_json,after_json)
            VALUES (?,'STUDENT_CORRECTION','student',?,
                jsonb_build_object('firstName',CAST(? AS TEXT),'lastName',CAST(? AS TEXT),'className',CAST(? AS TEXT)),
                jsonb_build_object('firstName',CAST(? AS TEXT),'lastName',CAST(? AS TEXT),'className',CAST(? AS TEXT)))
            """,auth.getName(),Long.toString(id),
            old.get("first_name"),old.get("last_name"),old.get("class_name"),first,last,klass);
        return Map.of("message","Schülerdaten geändert; Münzen und Praktika bleiben erhalten",
            "studentPk",id,"changed",true);
    }

    private void updateClassHistory(long id,String klass,String actor){
        List<Map<String,Object>> episodes=db.queryForList("""
            SELECT id FROM enrollment_episodes
            WHERE student_pk=? AND ends_on IS NULL ORDER BY id DESC LIMIT 1
            """,id);
        if(episodes.isEmpty())throw bad("Aktive Schulbesuchsepisode fehlt");
        long episode=((Number)episodes.get(0).get("id")).longValue();
        List<Map<String,Object>> current=db.queryForList("""
            SELECT id,effective_from FROM student_assignments
            WHERE episode_id=? AND effective_until IS NULL
            ORDER BY effective_from DESC,id DESC LIMIT 1 FOR UPDATE
            """,episode);
        if(current.isEmpty())throw bad("Aktuelle Klassenzuordnung fehlt");
        long assignment=((Number)current.get(0).get("id")).longValue();
        java.time.LocalDate from=((java.sql.Date)current.get(0).get("effective_from")).toLocalDate();
        java.time.LocalDate today=java.time.LocalDate.now();
        if(from.isAfter(today))throw bad("Klassenzuordnung liegt in der Zukunft");
        if(from.isEqual(today)){
            db.update("UPDATE student_assignments SET class_name=? WHERE id=?",klass,assignment);
        }else{
            db.update("UPDATE student_assignments SET effective_until=CURRENT_DATE-1 WHERE id=?",assignment);
            db.update("""
                INSERT INTO student_assignments(episode_id,class_name,grade,track,effective_from,created_by)
                SELECT ep.id,?,s.grade,s.track,CURRENT_DATE,?
                FROM enrollment_episodes ep JOIN students s ON s.id=ep.student_pk
                WHERE ep.id=?
                """,klass,actor,episode);
        }
    }

    private String validate(String s,String title,int max){
        if(s==null||s.isBlank()||s.trim().length()>max)throw bad(title+" fehlt oder zu lang");
        return s.trim();
    }
    private ResponseStatusException bad(String msg){
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,msg);
    }
}
