package de.igsnanstein.bso;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Print-ready confidential class report with per-pupil coins and event details. */
@RestController
@RequestMapping("/api/roster")
public class ClassCoinReportController {
    private final JdbcTemplate db;
    private static final DateTimeFormatter GERMAN=DateTimeFormatter.ofPattern("dd.MM.yyyy",Locale.GERMAN);
    ClassCoinReportController(JdbcTemplate db){this.db=db;}

    @GetMapping(value="/class/{className}/report.pdf",produces="application/pdf")
    public ResponseEntity<byte[]> report(@PathVariable String className){
        if(className==null||className.isBlank()||className.length()>50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Klasse ungültig");
        List<Map<String,Object>> students=db.queryForList("""
            SELECT id,first_name,last_name,class_name,grade
            FROM students WHERE active=true AND lower(class_name)=lower(?)
            ORDER BY last_name,first_name,id
            """,className);
        if(students.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Klasse nicht gefunden");
        try(PDDocument pdf=new PDDocument();ByteArrayOutputStream out=new ByteArrayOutputStream()){
            PDType0Font font=font(pdf);
            PDPage page=new PDPage(new PDRectangle(PDRectangle.A4.getHeight(),PDRectangle.A4.getWidth()));
            pdf.addPage(page);
            PDPageContentStream stream=new PDPageContentStream(pdf,page);
            float y=header(stream,font,className,students.size());
            for(Map<String,Object> student:students){
                long id=((Number)student.get("id")).longValue();
                int grade=((Number)student.get("grade")).intValue();
                List<String> details=new ArrayList<>();
                BigDecimal total=BigDecimal.ZERO;
                for(Map<String,Object> row:db.queryForList("""
                    SELECT e.title,g.coins
                    FROM coin_grants g JOIN events e ON e.id=g.event_id
                    JOIN enrollment_episodes ep ON ep.id=g.episode_id
                    WHERE ep.student_pk=? AND ep.ends_on IS NULL AND g.excluded=false
                      AND g.revoked_at IS NULL AND e.status<>'ABGEBROCHEN'
                      AND ((?<=10 AND g.student_grade BETWEEN 7 AND 10)
                        OR (?>=11 AND g.student_grade BETWEEN 11 AND 13))
                    ORDER BY e.end_date,e.title
                    """,id,grade,grade)){
                    BigDecimal coins=(BigDecimal)row.get("coins");
                    total=total.add(coins);
                    details.add(row.get("title")+" ("+format(coins)+")");
                }
                for(Map<String,Object> row:db.queryForList("""
                    SELECT i.company,i.coins,i.kind
                    FROM internships i JOIN enrollment_episodes ep ON ep.id=i.episode_id
                    WHERE ep.student_pk=? AND ep.ends_on IS NULL AND i.finalised
                      AND i.coin_block=?
                    ORDER BY i.starts_on,i.id
                    """,id,grade<=10?"SEK_I":"OBERSTUFE")){
                    BigDecimal coins=(BigDecimal)row.get("coins");
                    total=total.add(coins);
                    details.add("Praktikum "+row.get("company")+" ("+format(coins)+")");
                }
                for(Map<String,Object> row:db.queryForList("""
                    SELECT c.occurred_on,c.coins,
                      CASE c.counseling_type
                        WHEN 'SCHOOL_OFFICE' THEN 'Berufsberatung Schulsprechstunde'
                        WHEN 'AGENCY' THEN 'Berufsberatung in der Agentur'
                        ELSE 'Beratung Jobfux' END AS "label"
                    FROM consultations c JOIN enrollment_episodes ep ON ep.id=c.episode_id
                    WHERE ep.student_pk=? AND ep.ends_on IS NULL AND c.revoked_at IS NULL
                      AND c.coin_block=?
                    ORDER BY c.occurred_on,c.id
                    """,id,grade<=10?"SEK_I":"OBERSTUFE")){
                    BigDecimal coins=(BigDecimal)row.get("coins");
                    total=total.add(coins);
                    java.sql.Date date=(java.sql.Date)row.get("occurred_on");
                    details.add("Beratung "+date.toLocalDate().format(GERMAN)+
                        ": "+row.get("label")+" ("+format(coins)+")");
                }
                List<String> lines=wrap(details.isEmpty()?"Keine verbuchten Münzen":String.join("; ",details),
                    font,8.5f,465);
                String name=student.get("last_name")+", "+student.get("first_name");
                int offset=0;
                while(offset<lines.size()){
                    int canFit=(int)((y-52)/12);
                    if(canFit<1){
                        stream.close();
                        page=new PDPage(new PDRectangle(PDRectangle.A4.getHeight(),PDRectangle.A4.getWidth()));
                        pdf.addPage(page);
                        stream=new PDPageContentStream(pdf,page);
                        y=header(stream,font,className,students.size());
                        continue;
                    }
                    int count=Math.min(Math.min(canFit,35),lines.size()-offset);
                    float height=Math.max(26,12*count+8);
                    if(y-height<40){
                        stream.close();
                        page=new PDPage(new PDRectangle(PDRectangle.A4.getHeight(),PDRectangle.A4.getWidth()));
                        pdf.addPage(page);
                        stream=new PDPageContentStream(pdf,page);
                        y=header(stream,font,className,students.size());
                        continue;
                    }
                    write(stream,font,10,35,y-13,String.valueOf(name)+(offset==0?"":" (Forts.)"));
                    write(stream,font,9,211,y-13,String.valueOf(student.get("class_name")));
                    for(int line=0;line<count;line++)
                        write(stream,font,8.5f,269,y-12-12*line,lines.get(offset+line));
                    if(offset==0)write(stream,font,10,754,y-13,format(total));
                    stream.setStrokingColor(210f/255f,215f/255f,220f/255f);
                    stream.moveTo(35,y-height+1);stream.lineTo(806,y-height+1);stream.stroke();
                    y-=height;offset+=count;
                }
            }
            stream.close();pdf.save(out);
            String filename="BSO-Klassenuebersicht-"+className.replaceAll("[^a-zA-Z0-9_-]","_")+".pdf";
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename="+filename)
                .cacheControl(CacheControl.noStore())
                .body(out.toByteArray());
        }catch(Exception ex){
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                "Klassenübersicht konnte nicht erzeugt werden",ex);
        }
    }
    private float header(PDPageContentStream stream,PDType0Font font,String klass,int count)throws java.io.IOException {
        write(stream,font,15,35,565,"BSO-Münzstand – Klasse "+klass);
        write(stream,font,9,35,546,"Stand "+LocalDate.now().format(GERMAN)+
            " · "+count+" Schülerinnen und Schüler · Veranstaltungen, Praktika und Beratungen");
        write(stream,font,9,35,525,"Name");
        write(stream,font,9,211,525,"Klasse");
        write(stream,font,9,269,525,"Veranstaltungen / Praktika / Beratungen");
        write(stream,font,9,754,525,"Gesamt");
        stream.setStrokingColor(75f/255f,96f/255f,120f/255f);
        stream.moveTo(35,519);stream.lineTo(806,519);stream.stroke();
        return 513;
    }

    private PDType0Font font(PDDocument pdf)throws java.io.IOException{
        List<String> paths=List.of(
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/liberation2/LiberationSans-Regular.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf");
        for(String candidate:paths)if(Files.isRegularFile(Path.of(candidate)))
            return PDType0Font.load(pdf,Path.of(candidate).toFile());
        throw new java.io.IOException("Unicode-Schriftart für PDF-Klassenübersicht nicht vorhanden");
    }

    private static void write(PDPageContentStream content,PDType0Font font,float size,
        float x,float y,String text)throws java.io.IOException {
        content.beginText();content.setFont(font,size);content.newLineAtOffset(x,y);
        content.showText(text==null?"":text.replaceAll("[\\p{Cntrl}&&[^\\t]]"," "));
        content.endText();
    }

    private static List<String> wrap(String value,PDType0Font font,float size,float maxWidth)
        throws java.io.IOException{
        List<String> out=new ArrayList<>();
        StringBuilder current=new StringBuilder();
        for(String word:value.split("\\s+")){
            String candidate=current.isEmpty()?word:current+" "+word;
            if(font.getStringWidth(candidate)/1000f*size<=maxWidth){
                current=new StringBuilder(candidate);
            }else{
                if(!current.isEmpty()){out.add(current.toString());current=new StringBuilder();}
                if(font.getStringWidth(word)/1000f*size<=maxWidth){current.append(word);continue;}
                for(int start=0;start<word.length();){
                    int end=start+1;
                    while(end<word.length()&&font.getStringWidth(word.substring(start,end+1))/1000f*size<=maxWidth)end++;
                    out.add(word.substring(start,end));start=end;
                }
            }
        }
        if(!current.isEmpty())out.add(current.toString());
        return out.isEmpty()?List.of(""):out;
    }

    private static String format(BigDecimal value){
        return value.stripTrailingZeros().toPlainString().replace('.',',');
    }
}
