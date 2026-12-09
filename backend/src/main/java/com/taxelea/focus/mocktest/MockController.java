package com.taxelea.focus.mocktest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static com.taxelea.focus.mocktest.MockScoring.*;

@RestController
@RequestMapping("/api/v1/mocks")
public class MockController {
    private final JdbcTemplate db;
    public MockController(JdbcTemplate db){this.db=db;}
    private UUID user(Jwt jwt){return UUID.fromString(jwt.getSubject());}
    private LocalDate today(UUID u){return LocalDate.now(ZoneId.of(db.queryForObject("select timezone from users where id=?",String.class,u)));}
    private static ResponseStatusException bad(String s){return new ResponseStatusException(HttpStatus.BAD_REQUEST,s);}
    private static ResponseStatusException missing(){return new ResponseStatusException(HttpStatus.NOT_FOUND,"Mock or section not found");}
    public record SectionInput(@NotNull Subject subject,@NotNull Integer questions,@NotNull Integer correct,@NotNull Integer incorrect,@NotNull Integer correctMarkCents,@NotNull Integer wrongPenaltyCents,@NotNull Boolean qualifying){
        Section domain(){return new Section(subject,questions,correct,incorrect,correctMarkCents,wrongPenaltyCents,qualifying);}
    }
    public record Input(@NotBlank @Size(max=160) String name,@NotNull LocalDate testDate,@NotNull Preset preset,@NotNull @Min(0) @Max(1440) Integer durationMinutes,@Size(max=100) String source,@Size(max=2000) String notes,@NotEmpty @Size(max=5) List<@NotNull @Valid SectionInput> sections){}
    public record Header(UUID id,String name,LocalDate testDate,Preset preset,int durationMinutes,String source,String notes){}
    public record Mock(Header header,List<Section> sections,Result result){}
    public enum Reason { CONCEPT,CALCULATION,TIME_MANAGEMENT,MISREAD,GUESS,OTHER }
    public record MistakeInput(@NotNull Subject subject,@NotBlank @Size(max=120) String topic,@NotNull Reason reason,@Size(max=2000) String notes,@NotNull Boolean reviewed){}
    public record Mistake(UUID id,Subject subject,String topic,Reason reason,String notes,boolean reviewed){}
    private static final String SELECT="select id,name,test_date,preset,duration_minutes,source,notes from mock_tests where user_id=?";
    private static final org.springframework.jdbc.core.RowMapper<Header> HEADER=(r,n)->new Header(r.getObject("id",UUID.class),r.getString("name"),r.getObject("test_date",LocalDate.class),Preset.valueOf(r.getString("preset")),r.getInt("duration_minutes"),r.getString("source"),r.getString("notes"));
    private static final org.springframework.jdbc.core.RowMapper<Section> SECTION=(r,n)->new Section(Subject.valueOf(r.getString("subject")),r.getInt("questions"),r.getInt("correct"),r.getInt("incorrect"),r.getInt("correct_mark_cents"),r.getInt("wrong_penalty_cents"),r.getBoolean("qualifying"));
    private Header header(UUID u,UUID id){return db.query(SELECT+" and id=?",HEADER,u,id).stream().findFirst().orElseThrow(MockController::missing);}
    private Mock load(UUID u,Header h){var s=db.query("select * from mock_sections where user_id=? and mock_id=? order by subject",SECTION,u,h.id());return new Mock(h,s,calculate(h.preset(),s));}
    @GetMapping("/presets") public Map<Preset,List<Rule>> presets(){return Map.of(Preset.TIER_I,rules(Preset.TIER_I),Preset.TIER_II,rules(Preset.TIER_II));}
    @PutMapping("/{id}") @Transactional public Mock save(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody Input in){
        UUID u=user(jwt);if(in.testDate().isAfter(today(u)))throw bad("Mock date cannot be in the future");
        var sections=in.sections().stream().map(SectionInput::domain).toList(); Result result;
        try{result=calculate(in.preset(),sections);}catch(IllegalArgumentException e){throw bad(e.getMessage());}
        var h=new Header(id,in.name().strip(),in.testDate(),in.preset(),in.durationMinutes(),Objects.requireNonNullElse(in.source(),""),Objects.requireNonNullElse(in.notes(),""));
        db.update("""
            insert into mock_tests(user_id,id,test_date,name,preset,duration_minutes,source,notes) values(?,?,?,?,?,?,?,?)
            on conflict(user_id,id) do update set test_date=excluded.test_date,name=excluded.name,preset=excluded.preset,duration_minutes=excluded.duration_minutes,source=excluded.source,notes=excluded.notes
            """,u,id,h.testDate(),h.name(),h.preset().name(),h.durationMinutes(),h.source(),h.notes());
        // Upsert retained sections, preserving their error journal; removed sections cascade.
        for(var s:sections)db.update("""
            insert into mock_sections(user_id,mock_id,subject,questions,correct,incorrect,correct_mark_cents,wrong_penalty_cents,qualifying) values(?,?,?,?,?,?,?,?,?)
            on conflict(user_id,mock_id,subject) do update set questions=excluded.questions,correct=excluded.correct,incorrect=excluded.incorrect,correct_mark_cents=excluded.correct_mark_cents,wrong_penalty_cents=excluded.wrong_penalty_cents,qualifying=excluded.qualifying
            """,u,id,s.subject().name(),s.questions(),s.correct(),s.incorrect(),s.correctMarkCents(),s.wrongPenaltyCents(),s.qualifying());
        for(var subject:Subject.values())if(sections.stream().noneMatch(s->s.subject()==subject))db.update("delete from mock_sections where user_id=? and mock_id=? and subject=?",u,id,subject.name());
        return new Mock(h,sections,result);
    }
    @GetMapping("/{id}") @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ) public Mock get(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id){UUID u=user(jwt);return load(u,header(u,id));}
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id){if(db.update("delete from mock_tests where user_id=? and id=?",user(jwt),id)==0)throw missing();}
    private void range(LocalDate from,LocalDate to,UUID u){if(from.isAfter(to)||to.isAfter(today(u))||from.plusDays(365).isBefore(to))throw bad("Range must be 1–366 days ending no later than today");}
    @GetMapping @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ) public List<Mock> list(@AuthenticationPrincipal Jwt jwt,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,@RequestParam(defaultValue="50") int limit,@RequestParam(defaultValue="0") int offset){UUID u=user(jwt);range(from,to,u);if(limit<1||limit>200||offset<0)throw bad("Invalid pagination");return db.query(SELECT+" and test_date between ? and ? order by test_date desc,id limit ? offset ?",HEADER,u,from,to,limit,offset).stream().map(h->load(u,h)).toList();}
    public record Point(UUID id,LocalDate date,long marksCents,long maximumCents,java.math.BigDecimal percentage){}
    public record Analytics(Preset preset,int mockCount,Score aggregate,Map<Subject,Score> subjects,List<Point> trend,Subject weakestSubject){}
    @GetMapping("/analytics") @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ) public Analytics analytics(@AuthenticationPrincipal Jwt jwt,@RequestParam Preset preset,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){
        UUID u=user(jwt);range(from,to,u);
        var headers=db.query(SELECT+" and preset=? and test_date between ? and ? order by test_date,id",HEADER,u,preset.name(),from,to);
        // Fetch sections in one query rather than issuing one database request per mock.
        var grouped=new HashMap<UUID,List<Section>>();
        db.query(""" 
            select s.* from mock_sections s join mock_tests m on m.user_id=s.user_id and m.id=s.mock_id
            where m.user_id=? and m.preset=? and m.test_date between ? and ?
            """,r->{grouped.computeIfAbsent(r.getObject("mock_id",UUID.class),k->new ArrayList<>()).add(SECTION.mapRow(r,0));},u,preset.name(),from,to);
        var totals=new ArrayList<Score>();var bySubject=new EnumMap<Subject,List<Score>>(Subject.class);var trend=new ArrayList<Point>();
        for(var h:headers){var result=calculate(h.preset(),grouped.get(h.id()));var s=result.main();totals.add(s);trend.add(new Point(h.id(),h.testDate(),s.marksCents(),s.maximumCents(),s.percentage()));result.sections().forEach((k,v)->bySubject.computeIfAbsent(k,x->new ArrayList<>()).add(v));}
        var subjects=new EnumMap<Subject,Score>(Subject.class);bySubject.forEach((k,v)->subjects.put(k,combine(v)));
        var weakest=subjects.entrySet().stream().filter(e->e.getValue().accuracy()!=null).min(Comparator.comparing(e->e.getValue().accuracy())).map(Map.Entry::getKey).orElse(null);
        return new Analytics(preset,headers.size(),combine(totals),subjects,trend,weakest);
    }
    @PutMapping("/{mockId}/mistakes/{id}") @Transactional public Mistake saveMistake(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID mockId,@PathVariable UUID id,@Valid @RequestBody MistakeInput in){UUID u=user(jwt);
        // Lock parent to serialize against section replacement/deletion.
        if(db.query("select id from mock_tests where user_id=? and id=? for update",(r,n)->r.getObject(1,UUID.class),u,mockId).isEmpty())throw missing();
        if(!Boolean.TRUE.equals(db.queryForObject("select exists(select 1 from mock_sections where user_id=? and mock_id=? and subject=?)",Boolean.class,u,mockId,in.subject().name())))throw missing();
        String topic=in.topic().strip(),notes=Objects.requireNonNullElse(in.notes(),"");
        db.update("""
            insert into mock_mistakes(user_id,mock_id,id,subject,topic,reason,notes,reviewed) values(?,?,?,?,?,?,?,?)
            on conflict(user_id,mock_id,id) do update set subject=excluded.subject,topic=excluded.topic,reason=excluded.reason,notes=excluded.notes,reviewed=excluded.reviewed
            """,u,mockId,id,in.subject().name(),topic,in.reason().name(),notes,in.reviewed());return new Mistake(id,in.subject(),topic,in.reason(),notes,in.reviewed());}
    @GetMapping("/{mockId}/mistakes") @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ) public List<Mistake> mistakes(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID mockId){UUID u=user(jwt);header(u,mockId);return db.query("select * from mock_mistakes where user_id=? and mock_id=? order by reviewed,topic,id",(r,n)->new Mistake(r.getObject("id",UUID.class),Subject.valueOf(r.getString("subject")),r.getString("topic"),Reason.valueOf(r.getString("reason")),r.getString("notes"),r.getBoolean("reviewed")),u,mockId);}
    public record TopicErrors(Subject subject,String topic,long loggedErrors,long unreviewedErrors){}
    @GetMapping("/mistake-summary") @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ) public List<TopicErrors> mistakeSummary(@AuthenticationPrincipal Jwt jwt,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){UUID u=user(jwt);range(from,to,u);return db.query("""
        select e.subject,lower(e.topic) as topic,count(*) as total,count(*) filter(where not e.reviewed) as pending
        from mock_mistakes e join mock_tests m on m.user_id=e.user_id and m.id=e.mock_id
        where e.user_id=? and m.test_date between ? and ? group by e.subject,lower(e.topic) order by pending desc,total desc,e.subject,topic
        """,(r,n)->new TopicErrors(Subject.valueOf(r.getString("subject")),r.getString("topic"),r.getLong("total"),r.getLong("pending")),u,from,to);}
    @DeleteMapping("/{mockId}/mistakes/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteMistake(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID mockId,@PathVariable UUID id){if(db.update("delete from mock_mistakes where user_id=? and mock_id=? and id=?",user(jwt),mockId,id)==0)throw missing();}
}
