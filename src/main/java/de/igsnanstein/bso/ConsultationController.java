package de.igsnanstein.bso;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Individual dated counselling credits. A type is repeatable on different
 * dates; its fixed coin value is assigned on the server, never by the client.
 * Incorrect entries are revoked with a reason, not deleted.
 */
@RestController
@RequestMapping("/api/consultations")
public class ConsultationController {
    private final JdbcTemplate db;
    ConsultationController(JdbcTemplate db) { this.db=db; }

    enum Kind {
        SCHOOL_OFFICE("Berufsberatung Schulsprechstunde","0.5"),
        AGENCY("Berufsberatung in der Agentur","1"),
        JOBFUX("Beratung Jobfux","1");

        final String label;
        final BigDecimal coins;
        Kind(String label,String coins){
            this.label=label;
            this.coins=new BigDecimal(coins);
        }
    }

    record Booking(long studentPk,String type,LocalDate occurredOn) {}
    record Reversal(String reason) {}

    private Kind kind(String input){
        if(input==null)throw bad("Bitte die Beratungsart auswählen");
        try{return Kind.valueOf(input.trim().toUpperCase(Locale.ROOT));}
        catch(IllegalArgumentException ex){throw bad("Unbekannte Beratungsart");}
    }

    @GetMapping("/types")
    public List<Map<String,Object>> types(){
        List<Map<String,Object>> all=new ArrayList<>();
        for(Kind type:Kind.values())
            all.add(Map.of("code",type.name(),"label",type.label,"coins",type.coins));
        return all;
    }

    @GetMapping
    public List<Map<String,Object>> forStudent(@RequestParam long studentPk){
        if(studentPk<=0)throw bad("Ungültige Person");
        return db.queryForList("""
            SELECT id,counseling_type AS "type",
                CASE counseling_type
                    WHEN 'SCHOOL_OFFICE' THEN 'Berufsberatung Schulsprechstunde'
                    WHEN 'AGENCY' THEN 'Berufsberatung in der Agentur'
                    ELSE 'Beratung Jobfux' END AS "label",
                occurred_on AS "occurredOn",coins,
                revoked_at AS "revokedAt",revoke_reason AS "revokeReason"
            FROM consultations WHERE student_pk=?
            ORDER BY occurred_on DESC,id DESC
            """,studentPk);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String,Object> book(@RequestBody Booking input,Authentication auth){
        if(input==null||input.studentPk()<=0||input.occurredOn()==null)
            throw bad("Schüler und Gesprächsdatum sind erforderlich");
        Kind type=kind(input.type());
        LocalDate occurredOn=input.occurredOn();
        if(occurredOn.isAfter(LocalDate.now()))
            throw bad("Ein Gespräch darf erst nach seinem tatsächlichen Termin verbucht werden");
        List<Map<String,Object>> eligible=db.queryForList("""
            SELECT s.grade, ep.id AS "episodeId"
            FROM students s JOIN enrollment_episodes ep ON ep.student_pk=s.id
            WHERE s.id=? AND s.active=true AND ep.starts_on<=?
              AND (ep.ends_on IS NULL OR ep.ends_on>=?)
            ORDER BY ep.starts_on DESC, ep.id DESC LIMIT 1
            """,input.studentPk(),occurredOn,occurredOn);
        if(eligible.isEmpty())
            throw bad("Schüler am Beratungstermin nicht eingeschrieben oder nicht aktiv");
        Map<String,Object> student=eligible.get(0);
        int grade=((Number)student.get("grade")).intValue();
        String block=CoinRules.blockForGrade(grade).name();
        Long id;
        try{
            id=db.queryForObject("""
                INSERT INTO consultations
                  (student_pk,episode_id,counseling_type,occurred_on,student_grade,
                   coin_block,coins,recorded_by)
                VALUES (?,?,?,?,?,?,?,?) RETURNING id
                """,Long.class,input.studentPk(),student.get("episodeId"),
                type.name(),occurredOn,grade,block,type.coins,auth.getName());
        }catch(DataIntegrityViolationException ex){
            throw bad("Diese Beratungsart ist für diesen Schüler an diesem Datum bereits gebucht");
        }
        db.update("""
            INSERT INTO audit_events(actor,action,object_type,object_id,before_json,after_json)
            VALUES (?,'CONSULTATION_CREATE','consultation',?,CAST('null' AS JSONB),
                jsonb_build_object('type',CAST(? AS TEXT),'date',CAST(? AS TEXT),
                                   'coins',CAST(? AS NUMERIC)))
            """,auth.getName(),id.toString(),type.name(),occurredOn.toString(),type.coins);
        db.update("UPDATE certificates SET status='PRUEFUNG_ERFORDERLICH' WHERE student_pk=?",
            input.studentPk());
        return Map.of("message","Beratung verbucht","id",id,
            "label",type.label,"coins",type.coins);
    }

    @PostMapping("/{id}/revoke")
    @Transactional
    public Map<String,Object> revoke(@PathVariable long id,@RequestBody Reversal input,
                                     Authentication auth){
        if(id<=0)throw bad("Ungültige Buchungs-ID");
        String reason=input==null||input.reason()==null?"":input.reason().trim();
        if(reason.length()<8||reason.length()>500)
            throw bad("Bitte einen Korrekturgrund mit 8 bis 500 Zeichen angeben");
        List<Map<String,Object>> rows=db.queryForList("""
            SELECT student_pk,counseling_type,occurred_on,coins,revoked_at
            FROM consultations WHERE id=? FOR UPDATE
            """,id);
        if(rows.isEmpty())throw bad("Beratungsbuchung nicht gefunden");
        Map<String,Object> old=rows.get(0);
        if(old.get("revoked_at")!=null)throw bad("Beratung wurde bereits storniert");
        int count=db.update("""
            UPDATE consultations SET revoked_at=now(),revoked_by=?,revoke_reason=?
            WHERE id=? AND revoked_at IS NULL
            """,auth.getName(),reason,id);
        if(count!=1)throw bad("Buchung wurde parallel geändert – bitte aktualisieren");
        db.update("""
            INSERT INTO audit_events(actor,action,object_type,object_id,before_json,after_json)
            VALUES (?,'CONSULTATION_REVOKE','consultation',?,
              jsonb_build_object('type',CAST(? AS TEXT),'date',CAST(? AS TEXT),
                                 'coins',CAST(? AS NUMERIC)),
              jsonb_build_object('revoked',true,'reason',CAST(? AS TEXT)))
            """,auth.getName(),Long.toString(id),old.get("counseling_type"),
            old.get("occurred_on").toString(),old.get("coins"),reason);
        db.update("UPDATE certificates SET status='PRUEFUNG_ERFORDERLICH' WHERE student_pk=?",
            old.get("student_pk"));
        return Map.of("message","Beratungsbuchung storniert; Historie bleibt erhalten",
            "coins",old.get("coins"));
    }

    private ResponseStatusException bad(String text){
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,text);
    }
}
