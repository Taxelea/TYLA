package com.taxelea.focus.contribution;

import java.time.*;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static com.taxelea.focus.contribution.ContributionEngine.*;

@RestController
@RequestMapping("/api/v1/contributions")
public class ContributionController {
    private final JdbcTemplate db;
    public ContributionController(JdbcTemplate db){this.db=db;}
    /** Read a consistent snapshot across timezone, activity and focus records. */
    @GetMapping
    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
    public Report contributions(@AuthenticationPrincipal Jwt jwt,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(defaultValue="COMBINED") Metric metric) {
        UUID user=UUID.fromString(jwt.getSubject());
        String timezone=db.queryForObject("select timezone from users where id=?",String.class,user);
        ZoneId zone=ZoneId.of(timezone);
        Instant now=Instant.now(); LocalDate today=now.atZone(zone).toLocalDate();
        LocalDate end=to==null?today:to, start=from==null?end.minusDays(364):from;
        if(start.isAfter(end)||end.isAfter(today)||start.plusDays(365).isBefore(end))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Range must be 1–366 days and not end in the future");
        var activities=db.query("""
            select activity_date,sum(questions_attempted) as questions,sum(duration_minutes) as manual_minutes
            from activity_logs where user_id=? and activity_date<=? group by activity_date
            """,(r,n)->new Activity(r.getObject("activity_date",LocalDate.class),r.getLong("questions"),r.getLong("manual_minutes")),user,end);
        long cutoff=Math.min(now.toEpochMilli(),end.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli());
        var sessions=db.query("""
            select started_at_ms,ended_at_ms from focus_sessions where user_id=? and started_at_ms<? and duration_ms>0
            order by started_at_ms
            """,(r,n)->new Interval(r.getLong("started_at_ms"),r.getLong("ended_at_ms")),user,cutoff);
        var mocks=db.query("select test_date,count(*) as total from mock_tests where user_id=? and test_date<=? group by test_date",
            (r,n)->new MockDay(r.getObject("test_date",LocalDate.class),r.getLong("total")),user,end);
        return report(activities,sessions,mocks,zone,now,start,end,metric);
    }
}
