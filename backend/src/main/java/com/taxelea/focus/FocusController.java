package com.taxelea.focus;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

/** Finalized local session uploads, isolated by the authenticated user. */
@RestController
@RequestMapping("/api/v1/focus")
public class FocusController {
    private final JdbcTemplate db;
    public FocusController(JdbcTemplate db) { this.db = db; }
    public record Session(@NotNull UUID id, @NotNull @PositiveOrZero Long startedAtMs,
        @NotNull @PositiveOrZero Long endedAtMs, @NotNull @PositiveOrZero @Max(604800000) Long durationMs,
        @NotBlank @Pattern(regexp="COMPLETED|INTERRUPTED") String status,
        @NotBlank @Pattern(regexp="MANUAL_STOP|UNAPPROVED_APP|SCREEN_OFF|PERMISSION_REVOKED|MONITORING_GAP|MONITORING_UNAVAILABLE|SERVICE_STOPPED") String reason) {}
    private static final String SELECT = "select id, started_at_ms, ended_at_ms, duration_ms, status, reason from focus_sessions";
    private static final org.springframework.jdbc.core.RowMapper<Session> MAPPER = (r,n) -> new Session(r.getObject("id",UUID.class),r.getLong("started_at_ms"),r.getLong("ended_at_ms"),r.getLong("duration_ms"),r.getString("status"),r.getString("reason"));
    @PostMapping("/sessions") @Transactional
    public ResponseEntity<Session> save(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Session s) {
        if (s.endedAtMs() < s.startedAtMs() || s.endedAtMs()-s.startedAtMs()!=s.durationMs() || s.endedAtMs()>System.currentTimeMillis()+300000L || (s.status().equals("COMPLETED") != s.reason().equals("MANUAL_STOP")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Inconsistent session data");
        UUID user = UUID.fromString(jwt.getSubject());
        int inserted=db.update("insert into focus_sessions(user_id,id,started_at_ms,ended_at_ms,duration_ms,status,reason) values (?,?,?,?,?,?,?) on conflict(user_id,id) do nothing",user,s.id(),s.startedAtMs(),s.endedAtMs(),s.durationMs(),s.status(),s.reason());
        Session stored=db.queryForObject(SELECT+" where user_id=? and id=?",MAPPER,user,s.id());
        if(!s.equals(stored)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Session ID already exists with different data");
        return ResponseEntity.status(inserted==1?HttpStatus.CREATED:HttpStatus.OK).body(stored);
    }
    @GetMapping("/sessions")
    public List<Session> history(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue="100") int limit, @RequestParam(defaultValue="0") int offset) {
        if(limit<1||limit>500||offset<0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"limit must be 1–500 and offset nonnegative");
        return db.query(SELECT+" where user_id=? order by started_at_ms desc,id desc limit ? offset ?",MAPPER,UUID.fromString(jwt.getSubject()),limit,offset);
    }
    @GetMapping("/statistics")
    public Map<String,Object> statistics(@AuthenticationPrincipal Jwt jwt) {
        return db.queryForMap("select count(*) as sessions, coalesce(sum(duration_ms),0) as total_duration_ms, count(*) filter (where status='INTERRUPTED') as interrupted_sessions from focus_sessions where user_id=?",UUID.fromString(jwt.getSubject()));
    }
}
