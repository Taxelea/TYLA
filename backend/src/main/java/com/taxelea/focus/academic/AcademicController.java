package com.taxelea.focus.academic;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class AcademicController {
    private final JdbcTemplate db;
    public AcademicController(JdbcTemplate db) { this.db=db; }
    private UUID user(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }
    private LocalDate today(UUID u) {
        String zone=db.queryForObject("select timezone from users where id=?",String.class,u);
        return LocalDate.now(ZoneId.of(zone));
    }
    private void lockUser(UUID u) { db.queryForObject("select id from users where id=? for update",UUID.class,u); }
    private static ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST,message); }
    private static ResponseStatusException missing() { return new ResponseStatusException(HttpStatus.NOT_FOUND,"Resource not found"); }
    private static ResponseStatusException conflict(String message) { return new ResponseStatusException(HttpStatus.CONFLICT,message); }
    private static <T> T one(List<T> rows) { if(rows.isEmpty()) throw missing(); return rows.getFirst(); }
    private void subject(UUID u,UUID s) {
        if(!Boolean.TRUE.equals(db.queryForObject("select exists(select 1 from subjects where user_id=? and id=?)",Boolean.class,u,s))) throw missing();
    }
    private void topic(UUID u,UUID s,UUID t) {
        if(t!=null&&!Boolean.TRUE.equals(db.queryForObject("select exists(select 1 from topics where user_id=? and subject_id=? and id=?)",Boolean.class,u,s,t))) throw missing();
    }
    public record Name(@NotBlank @Size(max=100) String name) {}
    public record Subject(UUID id,String name) {}
    public record Topic(UUID id,UUID subjectId,String name) {}
    private static final RowMapper<Subject> SUBJECT=(r,n)->new Subject(r.getObject("id",UUID.class),r.getString("name"));
    private static final RowMapper<Topic> TOPIC=(r,n)->new Topic(r.getObject("id",UUID.class),r.getObject("subject_id",UUID.class),r.getString("name"));
    @GetMapping("/subjects") public List<Subject> subjects(@AuthenticationPrincipal Jwt jwt) {
        return db.query("select id,name from subjects where user_id=? order by lower(name),id",SUBJECT,user(jwt));
    }
    @PostMapping("/subjects") @ResponseStatus(HttpStatus.CREATED) public Subject createSubject(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Name name) {
        UUID id=UUID.randomUUID(); String value=name.name().strip();
        try { db.update("insert into subjects(user_id,id,name) values(?,?,?)",user(jwt),id,value); }
        catch(DuplicateKeyException e) { throw conflict("Subject name already exists"); }
        return new Subject(id,value);
    }
    @PutMapping("/subjects/{id}") public Subject renameSubject(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody Name name) {
        String value=name.name().strip();
        try { if(db.update("update subjects set name=? where user_id=? and id=?",value,user(jwt),id)==0) throw missing(); }
        catch(DuplicateKeyException e) { throw conflict("Subject name already exists"); }
        return new Subject(id,value);
    }
    @GetMapping("/subjects/{id}/topics") public List<Topic> topics(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id) {
        UUID u=user(jwt); subject(u,id); return db.query("select id,subject_id,name from topics where user_id=? and subject_id=? order by lower(name),id",TOPIC,u,id);
    }
    @PostMapping("/subjects/{id}/topics") @ResponseStatus(HttpStatus.CREATED) public Topic createTopic(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody Name name) {
        UUID u=user(jwt), t=UUID.randomUUID(); subject(u,id); String value=name.name().strip();
        try { db.update("insert into topics(user_id,subject_id,id,name) values(?,?,?,?)",u,id,t,value); }
        catch(DuplicateKeyException e) { throw conflict("Topic name already exists"); }
        return new Topic(t,id,value);
    }
    @PutMapping("/subjects/{id}/topics/{topicId}") public Topic renameTopic(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@PathVariable UUID topicId,@Valid @RequestBody Name name) {
        String value=name.name().strip();
        try { if(db.update("update topics set name=? where user_id=? and subject_id=? and id=?",value,user(jwt),id,topicId)==0) throw missing(); }
        catch(DuplicateKeyException e) { throw conflict("Topic name already exists"); }
        return new Topic(topicId,id,value);
    }
    public record ActivityInput(@NotNull UUID subjectId, UUID topicId,@NotNull LocalDate activityDate,
        @NotNull @Min(0) @Max(100000) Integer questionsAttempted,@Min(0) Integer correctAnswers,
        @NotNull @Min(0) @Max(1440) Integer durationMinutes,@Size(max=2000) String notes) {}
    public record Activity(UUID id,UUID subjectId,UUID topicId,LocalDate activityDate,int questionsAttempted,Integer correctAnswers,int durationMinutes,String notes) {}
    private static final String LOG_SELECT="select id,subject_id,topic_id,activity_date,questions_attempted,correct_answers,duration_minutes,notes from activity_logs";
    private static final RowMapper<Activity> LOG=(r,n)->new Activity(r.getObject("id",UUID.class),r.getObject("subject_id",UUID.class),r.getObject("topic_id",UUID.class),r.getObject("activity_date",LocalDate.class),r.getInt("questions_attempted"),r.getObject("correct_answers",Integer.class),r.getInt("duration_minutes"),r.getString("notes"));
    @PutMapping("/activities/{id}") @Transactional public Activity saveActivity(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody ActivityInput a) {
        UUID u=user(jwt);
        if(a.activityDate().isAfter(today(u)) || !AcademicRules.validActivity(a.questionsAttempted(),a.correctAnswers(),a.durationMinutes())) throw bad("Invalid date, question counts or duration");
        subject(u,a.subjectId()); topic(u,a.subjectId(),a.topicId()); String notes=Objects.requireNonNullElse(a.notes(),"");
        db.update("""
            insert into activity_logs(user_id,id,subject_id,topic_id,activity_date,questions_attempted,correct_answers,duration_minutes,notes)
            values(?,?,?,?,?,?,?,?,?) on conflict(user_id,id) do update set subject_id=excluded.subject_id,topic_id=excluded.topic_id,
            activity_date=excluded.activity_date,questions_attempted=excluded.questions_attempted,correct_answers=excluded.correct_answers,
            duration_minutes=excluded.duration_minutes,notes=excluded.notes
            """,u,id,a.subjectId(),a.topicId(),a.activityDate(),a.questionsAttempted(),a.correctAnswers(),a.durationMinutes(),notes);
        return new Activity(id,a.subjectId(),a.topicId(),a.activityDate(),a.questionsAttempted(),a.correctAnswers(),a.durationMinutes(),notes);
    }
    @GetMapping("/activities/{id}") public Activity activity(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id) {
        return one(db.query(LOG_SELECT+" where user_id=? and id=?",LOG,user(jwt),id));
    }
    @DeleteMapping("/activities/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteActivity(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id) {
        if(db.update("delete from activity_logs where user_id=? and id=?",user(jwt),id)==0) throw missing();
    }
    @GetMapping("/activities") public List<Activity> activities(@AuthenticationPrincipal Jwt jwt,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required=false) UUID subjectId,@RequestParam(defaultValue="100") int limit,@RequestParam(defaultValue="0") int offset) {
        if(!AcademicRules.validRange(from,to,366)||limit<1||limit>500||offset<0) throw bad("Invalid date range or pagination");
        UUID u=user(jwt); if(subjectId!=null) subject(u,subjectId);
        if(subjectId==null) return db.query(LOG_SELECT+" where user_id=? and activity_date between ? and ? order by activity_date desc,id limit ? offset ?",LOG,u,from,to,limit,offset);
        return db.query(LOG_SELECT+" where user_id=? and subject_id=? and activity_date between ? and ? order by activity_date desc,id limit ? offset ?",LOG,u,subjectId,from,to,limit,offset);
    }
    public record SlotInput(@NotNull UUID subjectId,@NotNull @Min(1) @Max(7) Integer weekday,@NotNull LocalTime startTime,@NotNull LocalTime endTime,
        @NotNull LocalDate validFrom,LocalDate validUntil,@NotNull @Min(0) @Max(100000) Integer targetQuestions,
        @Size(max=100) String title,@Pattern(regexp="GENERAL|LECTURE|PRACTICE|REVISION|MOCK|ANALYSIS") String activityType) {}
    public record Slot(UUID id,UUID subjectId,int weekday,LocalTime startTime,LocalTime endTime,LocalDate validFrom,LocalDate validUntil,int targetQuestions,String title,String activityType) {
        public String getStartTimeDisplay() { return SscCglPreset.formatTime(startTime); }
        public String getEndTimeDisplay() { return SscCglPreset.formatTime(endTime); }
    }
    private static final String SLOT_SELECT="select id,subject_id,weekday,start_time,end_time,valid_from,valid_until,target_questions,title,activity_type from timetable_slots";
    private static final RowMapper<Slot> SLOT=(r,n)->new Slot(r.getObject("id",UUID.class),r.getObject("subject_id",UUID.class),r.getInt("weekday"),r.getObject("start_time",LocalTime.class),r.getObject("end_time",LocalTime.class),r.getObject("valid_from",LocalDate.class),r.getObject("valid_until",LocalDate.class),r.getInt("target_questions"),r.getString("title"),r.getString("activity_type"));
    @PostMapping("/timetable") @ResponseStatus(HttpStatus.CREATED) @Transactional public Slot createSlot(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody SlotInput s) {
        UUID u=user(jwt); lockUser(u); return insertSlot(u,s);
    }
    private Slot insertSlot(UUID u,SlotInput s) {
        subject(u,s.subjectId());
        if(s.validFrom().isBefore(today(u))||s.validUntil()!=null&&s.validUntil().isBefore(s.validFrom())||!AcademicRules.validSlot(s.startTime(),s.endTime())||s.startTime().getSecond()!=0||s.endTime().getSecond()!=0||s.startTime().getNano()!=0||s.endTime().getNano()!=0) throw bad("Invalid slot dates or times (minute precision required)");
        LocalDate until=Objects.requireNonNullElse(s.validUntil(),LocalDate.of(9999,12,31));
        if(s.validFrom().getYear()>9999||until.getYear()>9999) throw bad("Slot date out of range");
        boolean overlap=db.query(SLOT_SELECT+" where user_id=? and weekday=? and start_time < ? and end_time > ? and valid_from<=? and (valid_until is null or valid_until>=?)",SLOT,u,s.weekday(),s.endTime(),s.startTime(),until,s.validFrom()).stream()
            .anyMatch(old->AcademicRules.sharedOccurrence(s.weekday(),s.validFrom(),until,old.validFrom(),old.validUntil()));
        if(overlap) throw conflict("Overlapping recurring slot");
        UUID id=UUID.randomUUID(); String title=Objects.requireNonNullElse(s.title(),"").strip();
        String type=Objects.requireNonNullElse(s.activityType(),"GENERAL");
        db.update("insert into timetable_slots(user_id,id,subject_id,weekday,start_time,end_time,valid_from,valid_until,target_questions,title,activity_type) values(?,?,?,?,?,?,?,?,?,?,?)",u,id,s.subjectId(),s.weekday(),s.startTime(),s.endTime(),s.validFrom(),s.validUntil(),s.targetQuestions(),title,type);
        return new Slot(id,s.subjectId(),s.weekday(),s.startTime(),s.endTime(),s.validFrom(),s.validUntil(),s.targetQuestions(),title,type);
    }
    public record Preset(String id,String name,List<SscCglPreset.Block> blocks) {}
    @GetMapping("/timetable/presets/ssc-cgl-aso-mea") public Preset sscPreset() {
        return new Preset(SscCglPreset.ID,SscCglPreset.NAME,SscCglPreset.blocks());
    }
    public record PresetInstall(@NotNull LocalDate validFrom) {}
    public record PresetResult(String presetId,LocalDate validFrom,int createdSlots,boolean alreadyApplied) {}
    @PostMapping("/timetable/presets/ssc-cgl-aso-mea/apply") @Transactional
    public PresetResult applySscPreset(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody PresetInstall req) {
        UUID u=user(jwt); lockUser(u); LocalDate from=req.validFrom();
        if(Boolean.TRUE.equals(db.queryForObject("select exists(select 1 from timetable_preset_installs where user_id=? and preset_id=? and valid_from=?)",Boolean.class,u,SscCglPreset.ID,from)))
            return new PresetResult(SscCglPreset.ID,from,0,true);
        if(from.isBefore(today(u))||from.getYear()>9999) throw bad("Choose today or a future start date");
        Map<String,UUID> subjects=new HashMap<>();
        for(var b:SscCglPreset.blocks()) {
            UUID sid=subjects.computeIfAbsent(b.subject(),name->{
                db.update("insert into subjects(user_id,id,name) values(?,?,?) on conflict do nothing",u,UUID.randomUUID(),name);
                return db.queryForObject("select id from subjects where user_id=? and lower(name)=lower(?)",UUID.class,u,name);
            });
            insertSlot(u,new SlotInput(sid,b.weekday(),b.startTime(),b.endTime(),from,null,b.targetQuestions(),b.title(),b.activityType()));
        }
        db.update("insert into timetable_preset_installs(user_id,preset_id,valid_from) values(?,?,?)",u,SscCglPreset.ID,from);
        return new PresetResult(SscCglPreset.ID,from,SscCglPreset.blocks().size(),false);
    }
    public record Retirement(@NotNull LocalDate validUntil) {}
    @PutMapping("/timetable/{id}/retire") @Transactional public Slot retire(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody Retirement req) {
        UUID u=user(jwt); lockUser(u); Slot s=one(db.query(SLOT_SELECT+" where user_id=? and id=?",SLOT,u,id)); LocalDate end=req.validUntil();
        if(end.isBefore(today(u))||end.isBefore(s.validFrom())||s.validUntil()!=null&&end.isAfter(s.validUntil())) throw bad("Retirement must shorten the schedule without changing past dates");
        db.update("update timetable_slots set valid_until=? where user_id=? and id=?",end,u,id);
        return new Slot(id,s.subjectId(),s.weekday(),s.startTime(),s.endTime(),s.validFrom(),end,s.targetQuestions(),s.title(),s.activityType());
    }
    @DeleteMapping("/timetable/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional public void cancelFutureSlot(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id) {
        UUID u=user(jwt); lockUser(u); Slot s=one(db.query(SLOT_SELECT+" where user_id=? and id=?",SLOT,u,id));
        if(!s.validFrom().isAfter(today(u))) throw conflict("Retire an effective slot instead of deleting history");
        db.update("delete from timetable_slots where user_id=? and id=?",u,id);
    }
    public record PlannedSlot(Slot slot,LocalDate date,String status) {}
    @GetMapping("/timetable") public List<PlannedSlot> timetable(@AuthenticationPrincipal Jwt jwt,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to) {
        if(!AcademicRules.validRange(from,to,31)) throw bad("Timetable range must be 1–31 days");
        return schedule(user(jwt),from,to);
    }
    private List<PlannedSlot> schedule(UUID u,LocalDate from,LocalDate to) {
        List<Slot> slots=db.query(SLOT_SELECT+" where user_id=? and valid_from<=? and (valid_until is null or valid_until>=?) order by start_time,id",SLOT,u,to,from);
        Map<String,String> statuses=new HashMap<>();
        db.query("select slot_id,activity_date,status from timetable_completions where user_id=? and activity_date between ? and ?",r->{statuses.put(r.getObject("slot_id",UUID.class)+":"+r.getObject("activity_date",LocalDate.class),r.getString("status"));},u,from,to);
        List<PlannedSlot> result=new ArrayList<>();
        for(LocalDate d=from;!d.isAfter(to);d=d.plusDays(1)) for(Slot s:slots) if(AcademicRules.occurs(d,s.weekday(),s.validFrom(),s.validUntil())) result.add(new PlannedSlot(s,d,statuses.getOrDefault(s.id()+":"+d,"PENDING")));
        return result;
    }
    public record Completion(@NotBlank @Pattern(regexp="COMPLETED|SKIPPED|PENDING") String status) {}
    @PutMapping("/timetable/{id}/completions/{date}") @Transactional public PlannedSlot completion(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@PathVariable @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,@Valid @RequestBody Completion c) {
        UUID u=user(jwt); lockUser(u); Slot s=one(db.query(SLOT_SELECT+" where user_id=? and id=?",SLOT,u,id));
        if(date.isAfter(today(u))||!AcademicRules.occurs(date,s.weekday(),s.validFrom(),s.validUntil())) throw bad("Date does not match an elapsed or current slot");
        if(c.status().equals("PENDING")) db.update("delete from timetable_completions where user_id=? and slot_id=? and activity_date=?",u,id,date);
        else db.update("insert into timetable_completions(user_id,slot_id,activity_date,status) values(?,?,?,?) on conflict(user_id,slot_id,activity_date) do update set status=excluded.status",u,id,date,c.status());
        return new PlannedSlot(s,date,c.status());
    }
    public record Goal(@NotNull @Min(0) @Max(100000) Integer targetQuestions,@NotNull @Min(0) @Max(1440) Integer targetMinutes) {}
    @PutMapping("/goals/{date}") public Goal goal(@AuthenticationPrincipal Jwt jwt,@PathVariable @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,@Valid @RequestBody Goal g) {
        db.update("insert into daily_goals(user_id,goal_date,target_questions,target_minutes) values(?,?,?,?) on conflict(user_id,goal_date) do update set target_questions=excluded.target_questions,target_minutes=excluded.target_minutes",user(jwt),date,g.targetQuestions(),g.targetMinutes()); return g;
    }
    public record DailySummary(LocalDate date,long questionsAttempted,long correctAnswers,long scoredAttempts,Double accuracy,long loggedMinutes,long plannedMinutes,long plannedQuestions,long plannedSlots,long completedSlots,Goal goal) {}
    @GetMapping("/academic/daily/{date}") @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ) public DailySummary daily(@AuthenticationPrincipal Jwt jwt,@PathVariable @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date) {
        UUID u=user(jwt); var totals=db.queryForMap("""
            select coalesce(sum(questions_attempted),0) as attempted, coalesce(sum(correct_answers),0) as correct,
            coalesce(sum(questions_attempted) filter(where correct_answers is not null),0) as scored, coalesce(sum(duration_minutes),0) as minutes
            from activity_logs where user_id=? and activity_date=?
            """,u,date);
        var slots=schedule(u,date,date); long attempted=((Number)totals.get("attempted")).longValue(),correct=((Number)totals.get("correct")).longValue(),scored=((Number)totals.get("scored")).longValue();
        long planned=slots.stream().mapToLong(s->Duration.between(s.slot().startTime(),s.slot().endTime()).toMinutes()).sum();
        long plannedQuestions=slots.stream().mapToLong(s->s.slot().targetQuestions()).sum();
        long completed=slots.stream().filter(s->s.status().equals("COMPLETED")).count();
        Goal goal=db.query("select target_questions,target_minutes from daily_goals where user_id=? and goal_date=?",(r,n)->new Goal(r.getInt(1),r.getInt(2)),u,date).stream().findFirst().orElse(null);
        return new DailySummary(date,attempted,correct,scored,AcademicRules.accuracy(correct,scored),((Number)totals.get("minutes")).longValue(),planned,plannedQuestions,slots.size(),completed,goal);
    }
}
