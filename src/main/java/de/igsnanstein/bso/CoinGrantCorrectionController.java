package de.igsnanstein.bso;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Reverses incorrect event awards with actor, reason, timestamp and certificate invalidation. */
@RestController
@RequestMapping("/api/coin-grants")
public class CoinGrantCorrectionController {
    private final JdbcTemplate db;
    CoinGrantCorrectionController(JdbcTemplate db){this.db=db;}

    record Revoke(List<Long> grantIds,String reason) {}

    @GetMapping
    public List<Map<String,Object>> list(@RequestParam long eventId,
                                         @RequestParam(required=false,defaultValue="") String className){
        if(eventId<=0||className.length()>50)throw bad("Veranstaltung oder Klasse ungültig");
        return db.queryForList("""
            SELECT g.id,g.coins,s.first_name AS "firstName",s.last_name AS "lastName",
              s.class_name AS "className",s.student_id AS "studentId",g.recorded_at AS "recordedAt",
              g.revoked_at AS "revokedAt",g.revoke_reason AS "revokeReason",g.excluded AS "excluded"
            FROM coin_grants g JOIN students s ON s.id=g.student_pk
            WHERE g.event_id=? AND (?='' OR lower(s.class_name)=lower(?))
            ORDER BY s.class_name,s.last_name,s.first_name,g.id
            """,eventId,className,className);
    }

    @PostMapping("/revoke")
    @Transactional
    public Map<String,Object> revoke(@RequestBody Revoke change,Authentication auth){
        if(change==null||change.grantIds()==null||change.grantIds().isEmpty()
            ||change.grantIds().size()>100)
            throw bad("Bitte 1 bis 100 Münzbuchungen auswählen");
        String reason=change.reason()==null?"":change.reason().trim();
        if(reason.length()<8||reason.length()>500)
            throw bad("Bitte einen nachvollziehbaren Korrekturgrund (8 bis 500 Zeichen) angeben");
        Set<Long> unique=new LinkedHashSet<>(change.grantIds());
        if(unique.size()!=change.grantIds().size()||unique.contains(null)
            ||unique.stream().anyMatch(id->id<=0))
            throw bad("Ungültige oder doppelte Münzbuchungs-IDs");
        BigDecimal sum=BigDecimal.ZERO;
        Set<Long> affected=new HashSet<>();
        for(Long id:unique){
            List<Map<String,Object>> rows=db.queryForList("""
                SELECT g.id,g.coins,g.student_pk,g.event_id,g.revoked_at,g.excluded
                FROM coin_grants g WHERE g.id=? FOR UPDATE
                """,id);
            if(rows.isEmpty()||rows.get(0).get("revoked_at")!=null
                ||Boolean.TRUE.equals(rows.get(0).get("excluded")))
                throw bad("Eine Münzbuchung wurde bereits korrigiert oder ist nicht mehr anrechenbar; bitte aktualisieren");
            Map<String,Object> row=rows.get(0);
            int changed=db.update("""
                UPDATE coin_grants SET revoked_at=now(),revoked_by=?,revoke_reason=?,
                    excluded=true,exclusion_reason='FEHLBUCHUNG'
                WHERE id=? AND revoked_at IS NULL AND excluded=false
                """,auth.getName(),reason,id);
            if(changed!=1)throw bad("Buchung wurde parallel geändert – bitte aktualisieren");
            sum=sum.add((BigDecimal)row.get("coins"));
            affected.add(((Number)row.get("student_pk")).longValue());
            db.update("""
                INSERT INTO audit_events(actor,action,object_type,object_id,before_json,after_json)
                VALUES (?,'COIN_GRANT_REVOKE','coin_grant',?,
                    jsonb_build_object('studentPk',CAST(? AS BIGINT),'eventId',CAST(? AS BIGINT),'coins',CAST(? AS NUMERIC)),
                    jsonb_build_object('reason',CAST(? AS TEXT),'revoked',true))
                """,auth.getName(),id.toString(),row.get("student_pk"),row.get("event_id"),row.get("coins"),reason);
        }
        for(Long pk:affected)
            db.update("UPDATE certificates SET status='PRUEFUNG_ERFORDERLICH' WHERE student_pk=?",pk);
        return Map.of("message","Fehlbuchungen storniert – historisch weiterhin nachvollziehbar",
            "count",unique.size(),"coins",sum,"students",affected.size());
    }

    private ResponseStatusException bad(String text){
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,text);
    }
}
