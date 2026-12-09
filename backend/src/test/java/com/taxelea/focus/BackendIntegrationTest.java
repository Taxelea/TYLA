package com.taxelea.focus;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class BackendIntegrationTest {
    @Container static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");
    @DynamicPropertySource static void properties(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", postgres::getJdbcUrl);
        r.add("spring.datasource.username", postgres::getUsername);
        r.add("spring.datasource.password", postgres::getPassword);
        r.add("taxelea.jwt-secret", () -> "AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8="); // test only
    }
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    String uniqueEmail() { return UUID.randomUUID()+"@example.test"; }
    String body(Object o) throws Exception { return json.writeValueAsString(o); }
    JsonNode register(String email) throws Exception {
        return json.readTree(mvc.perform(post("/api/v1/auth/register").contentType("application/json")
            .content(body(Map.of("email",email,"displayName","Student","password","test-password-12345","timezone","Asia/Kolkata"))))
            .andExpect(status().isCreated()).andExpect(header().string("Cache-Control","no-store")).andReturn().getResponse().getContentAsString());
    }
    String bearer(JsonNode token) { return "Bearer "+token.get("accessToken").asText(); }
    @Test void anonymousAccessRejected() throws Exception {
        mvc.perform(get("/api/v1/focus/sessions")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/users/me").header("Authorization","Bearer invalid")).andExpect(status().isUnauthorized());
    }
    @Test void loginAndProfile() throws Exception {
        String email=uniqueEmail(); var token=register(email);
        mvc.perform(get("/api/v1/users/me").header("Authorization",bearer(token))).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email)).andExpect(jsonPath("$.passwordHash").doesNotExist());
        mvc.perform(patch("/api/v1/users/me").header("Authorization",bearer(token)).contentType("application/json").content(body(Map.of("displayName","New Name","timezone","UTC")))).andExpect(status().isOk()).andExpect(jsonPath("$.timezone").value("UTC"));
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(body(Map.of("email",email,"password","test-password-12345")))).andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(body(Map.of("email",email,"password","wrong-password")))).andExpect(status().isUnauthorized());
    }
    @Test void refreshRotatesAndLogoutRevokes() throws Exception {
        var token=register(uniqueEmail()); String old=token.get("refreshToken").asText();
        String payload=body(Map.of("refreshToken",old));
        var next=json.readTree(mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content(payload)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertNotEquals(old,next.get("refreshToken").asText());
        mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content(payload)).andExpect(status().isUnauthorized());
        String newPayload=body(Map.of("refreshToken",next.get("refreshToken").asText()));
        mvc.perform(post("/api/v1/auth/logout").contentType("application/json").content(newPayload)).andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content(newPayload)).andExpect(status().isUnauthorized());
    }
    @Test void focusIdempotencyAndIsolation() throws Exception {
        String a=bearer(register(uniqueEmail())), b=bearer(register(uniqueEmail()));
        long end=System.currentTimeMillis(); String id=UUID.randomUUID().toString();
        var session=new java.util.HashMap<String,Object>(Map.of("id",id,"startedAtMs",end-60000,"endedAtMs",end,"durationMs",60000,"status","COMPLETED","reason","MANUAL_STOP"));
        mvc.perform(post("/api/v1/focus/sessions").header("Authorization",a).contentType("application/json").content(body(session))).andExpect(status().isCreated());
        mvc.perform(post("/api/v1/focus/sessions").header("Authorization",a).contentType("application/json").content(body(session))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/focus/sessions").header("Authorization",b)).andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(get("/api/v1/focus/statistics").header("Authorization",b)).andExpect(status().isOk()).andExpect(jsonPath("$.sessions").value(0));
        session.put("startedAtMs",end-30000); session.put("durationMs",30000);
        mvc.perform(post("/api/v1/focus/sessions").header("Authorization",a).contentType("application/json").content(body(session))).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/focus/sessions").header("Authorization",b).contentType("application/json").content(body(session))).andExpect(status().isCreated());
        mvc.perform(get("/api/v1/focus/statistics").header("Authorization",a)).andExpect(status().isOk()).andExpect(jsonPath("$.total_duration_ms").value(60000));
        session.put("durationMs",1);
        mvc.perform(post("/api/v1/focus/sessions").header("Authorization",a).contentType("application/json").content(body(session))).andExpect(status().isBadRequest());
        session.put("durationMs",30000); session.put("userId",UUID.randomUUID().toString());
        mvc.perform(post("/api/v1/focus/sessions").header("Authorization",a).contentType("application/json").content(body(session))).andExpect(status().isBadRequest());
    }

    String createSubject(String token,String name) throws Exception {
        return json.readTree(mvc.perform(post("/api/v1/subjects").header("Authorization",token).contentType("application/json").content(body(Map.of("name",name))))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();
    }
    @Test void academicOwnershipAndTopicValidation() throws Exception {
        String a=bearer(register(uniqueEmail())), b=bearer(register(uniqueEmail()));
        String subject=createSubject(a,"Quant"), other=createSubject(a,"Reasoning");
        mvc.perform(post("/api/v1/subjects").header("Authorization",a).contentType("application/json").content(body(Map.of("name"," quant ")))).andExpect(status().isConflict());
        String topic=json.readTree(mvc.perform(post("/api/v1/subjects/"+subject+"/topics").header("Authorization",a).contentType("application/json").content(body(Map.of("name","Algebra"))))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();
        mvc.perform(get("/api/v1/subjects").header("Authorization",b)).andExpect(content().json("[]"));
        mvc.perform(get("/api/v1/subjects/"+subject+"/topics").header("Authorization",b)).andExpect(status().isNotFound());
        String date=java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")).toString();
        String path="/api/v1/activities/"+UUID.randomUUID();
        var data=new java.util.HashMap<String,Object>(Map.of("subjectId",subject,"topicId",topic,"activityDate",date,"questionsAttempted",40,"correctAnswers",30,"durationMinutes",50));
        mvc.perform(put(path).header("Authorization",b).contentType("application/json").content(body(data))).andExpect(status().isNotFound());
        data.put("subjectId",other);
        mvc.perform(put(path).header("Authorization",a).contentType("application/json").content(body(data))).andExpect(status().isNotFound());
        data.put("subjectId",subject);
        mvc.perform(put(path).header("Authorization",a).contentType("application/json").content(body(data))).andExpect(status().isOk());
        mvc.perform(get(path).header("Authorization",b)).andExpect(status().isNotFound());
        mvc.perform(delete(path).header("Authorization",b)).andExpect(status().isNotFound());
    }
    @Test void questionDumpEditsAndWeightedAccuracy() throws Exception {
        String a=bearer(register(uniqueEmail())), subject=createSubject(a,"Quant");
        String date=java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")).toString();
        String path="/api/v1/activities/"+UUID.randomUUID();
        var data=new java.util.HashMap<String,Object>(Map.of("subjectId",subject,"activityDate",date,"questionsAttempted",40,"correctAnswers",30,"durationMinutes",50));
        for(int i=0;i<2;i++) mvc.perform(put(path).header("Authorization",a).contentType("application/json").content(body(data))).andExpect(status().isOk());
        data.put("correctAnswers",41);
        mvc.perform(put(path).header("Authorization",a).contentType("application/json").content(body(data))).andExpect(status().isBadRequest());
        data.put("correctAnswers",20);
        mvc.perform(put(path).header("Authorization",a).contentType("application/json").content(body(data))).andExpect(status().isOk());
        data.remove("correctAnswers"); data.put("questionsAttempted",60);
        mvc.perform(put("/api/v1/activities/"+UUID.randomUUID()).header("Authorization",a).contentType("application/json").content(body(data))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/activities").param("from",date).param("to",date).header("Authorization",a)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/v1/academic/daily/"+date).header("Authorization",a)).andExpect(status().isOk()).andExpect(jsonPath("$.questionsAttempted").value(100)).andExpect(jsonPath("$.scoredAttempts").value(40)).andExpect(jsonPath("$.accuracy").value(50.0));
        mvc.perform(delete(path).header("Authorization",a)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/academic/daily/"+date).header("Authorization",a)).andExpect(jsonPath("$.questionsAttempted").value(60));
    }
    @Test void recurringScheduleAndDailyGoals() throws Exception {
        String a=bearer(register(uniqueEmail())), subject=createSubject(a,"Quant");
        var day=java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")); String date=day.toString();
        var slot=Map.of("subjectId",subject,"weekday",day.getDayOfWeek().getValue(),"startTime","07:00","endTime","09:00","validFrom",date,"targetQuestions",50);
        String id=json.readTree(mvc.perform(post("/api/v1/timetable").header("Authorization",a).contentType("application/json").content(body(slot))).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();
        mvc.perform(post("/api/v1/timetable").header("Authorization",a).contentType("application/json").content(body(slot))).andExpect(status().isConflict());
        String completion="/api/v1/timetable/"+id+"/completions/";
        mvc.perform(put(completion+date).header("Authorization",a).contentType("application/json").content(body(Map.of("status","COMPLETED")))).andExpect(status().isOk());
        mvc.perform(put(completion+day.plusWeeks(1)).header("Authorization",a).contentType("application/json").content(body(Map.of("status","COMPLETED")))).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/timetable").param("from",date).param("to",day.plusWeeks(1).toString()).header("Authorization",a)).andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("COMPLETED")).andExpect(jsonPath("$[1].status").value("PENDING"));
        mvc.perform(put("/api/v1/goals/"+date).header("Authorization",a).contentType("application/json").content(body(Map.of("targetQuestions",100,"targetMinutes",300)))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/academic/daily/"+date).header("Authorization",a)).andExpect(jsonPath("$.plannedMinutes").value(120)).andExpect(jsonPath("$.completedSlots").value(1)).andExpect(jsonPath("$.goal.targetQuestions").value(100));
        mvc.perform(put("/api/v1/timetable/"+id+"/retire").header("Authorization",a).contentType("application/json").content(body(Map.of("validUntil",date)))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/timetable").param("from",date).param("to",day.plusWeeks(1).toString()).header("Authorization",a)).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].status").value("COMPLETED"));
    }
    @Test void sscPresetPreviewApplyAndRetry() throws Exception {
        String a=bearer(register(uniqueEmail())), b=bearer(register(uniqueEmail()));
        var day=java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
        String start=day.toString(), end=day.plusDays(6).toString();
        String route="/api/v1/timetable/presets/ssc-cgl-aso-mea";
        mvc.perform(get(route).header("Authorization",a)).andExpect(status().isOk()).andExpect(jsonPath("$.blocks.length()").value(51)).andExpect(jsonPath("$.blocks[0].startTimeDisplay").value("8:00 AM")).andExpect(jsonPath("$.blocks[0].endTimeDisplay").value("10:00 AM"));
        String payload=body(Map.of("validFrom",start));
        mvc.perform(post(route+"/apply").header("Authorization",a).contentType("application/json").content(payload)).andExpect(status().isOk()).andExpect(jsonPath("$.createdSlots").value(51));
        mvc.perform(post(route+"/apply").header("Authorization",a).contentType("application/json").content(payload)).andExpect(status().isOk()).andExpect(jsonPath("$.alreadyApplied").value(true));
        mvc.perform(get("/api/v1/timetable").param("from",start).param("to",end).header("Authorization",a)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(51));
        mvc.perform(get("/api/v1/timetable").param("from",start).param("to",end).header("Authorization",b)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }
    @Test void sscPresetConflictRollsBackAllChanges() throws Exception {
        String a=bearer(register(uniqueEmail())), subject=createSubject(a,"Existing subject");
        var day=java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
        String date=day.toString();
        var slot=Map.of("subjectId",subject,"weekday",7,"startTime","16:00","endTime","17:00","validFrom",date,"targetQuestions",0);
        mvc.perform(post("/api/v1/timetable").header("Authorization",a).contentType("application/json").content(body(slot))).andExpect(status().isCreated());
        mvc.perform(post("/api/v1/timetable/presets/ssc-cgl-aso-mea/apply").header("Authorization",a).contentType("application/json").content(body(Map.of("validFrom",date)))).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/timetable").param("from",date).param("to",day.plusDays(6).toString()).header("Authorization",a)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/v1/subjects").header("Authorization",a)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }
    @Test void contributionCalendarOwnershipAndRecalculation() throws Exception {
        String a=bearer(register(uniqueEmail())), b=bearer(register(uniqueEmail()));
        var zone=java.time.ZoneId.of("Asia/Kolkata");
        var today=java.time.LocalDate.now(zone); var yesterday=today.minusDays(1);
        String subject=createSubject(a,"Maths"), path="/api/v1/activities/"+UUID.randomUUID();
        mvc.perform(get("/api/v1/contributions")).andExpect(status().isUnauthorized());
        mvc.perform(put(path).header("Authorization",a).contentType("application/json")
            .content(body(Map.of("subjectId",subject,"activityDate",yesterday.toString(),"questionsAttempted",50,"correctAnswers",40,"durationMinutes",30))))
            .andExpect(status().isOk());
        long end=yesterday.atTime(12,0).atZone(zone).toInstant().toEpochMilli();
        mvc.perform(post("/api/v1/focus/sessions").header("Authorization",a).contentType("application/json")
            .content(body(Map.of("id",UUID.randomUUID().toString(),"startedAtMs",end-120000,"endedAtMs",end,"durationMs",120000,"status","INTERRUPTED","reason","UNAPPROVED_APP"))))
            .andExpect(status().isCreated());
        String endpoint="/api/v1/contributions";
        mvc.perform(get(endpoint).header("Authorization",a).param("from",yesterday.toString()).param("to",today.toString()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.days.length()").value(2))
            .andExpect(jsonPath("$.days[0].questionsAttempted").value(50)).andExpect(jsonPath("$.focusMillis").value(120000))
            .andExpect(jsonPath("$.streak.current").value(1)).andExpect(jsonPath("$.activeDays").value(1));
        mvc.perform(get(endpoint).header("Authorization",b)).andExpect(status().isOk())
            .andExpect(jsonPath("$.days.length()").value(365)).andExpect(jsonPath("$.activeDays").value(0));
        mvc.perform(delete(path).header("Authorization",a)).andExpect(status().isNoContent());
        mvc.perform(get(endpoint).header("Authorization",a).param("metric","QUESTIONS"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.streak.current").value(0));
        mvc.perform(get(endpoint).header("Authorization",a).param("metric","FOCUS"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.streak.current").value(1));
        mvc.perform(get(endpoint).header("Authorization",a).param("to",today.plusDays(1).toString())).andExpect(status().isBadRequest());
    }

    @Test void mockScoresOwnershipAndContribution() throws Exception {
        String a=bearer(register(uniqueEmail())),b=bearer(register(uniqueEmail()));
        String date=java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")).toString();
        String path="/api/v1/mocks/"+UUID.randomUUID();
        var sections=java.util.List.of("MATHEMATICS","REASONING","GK_GS","ENGLISH").stream().map(subject->Map.of("subject",subject,"questions",25,"correct",20,"incorrect",3,"correctMarkCents",200,"wrongPenaltyCents",50,"qualifying",false)).toList();
        String data=body(Map.of("name","Mock 1","testDate",date,"preset","TIER_I","durationMinutes",60,"source","Testbook","sections",sections));
        for(int i=0;i<2;i++)mvc.perform(put(path).header("Authorization",a).contentType("application/json").content(data)).andExpect(status().isOk()).andExpect(jsonPath("$.result.main.marksCents").value(15400));
        mvc.perform(get(path).header("Authorization",b)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/mocks/analytics").header("Authorization",a).param("from",date).param("to",date).param("preset","TIER_I")).andExpect(status().isOk()).andExpect(jsonPath("$.mockCount").value(1));
        String mistake=path+"/mistakes/"+UUID.randomUUID();
        mvc.perform(put(mistake).header("Authorization",a).contentType("application/json").content(body(Map.of("subject","MATHEMATICS","topic","Algebra","reason","CONCEPT","reviewed",false)))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/mocks/mistake-summary").header("Authorization",a).param("from",date).param("to",date)).andExpect(status().isOk()).andExpect(jsonPath("$[0].unreviewedErrors").value(1));
        mvc.perform(get("/api/v1/contributions").header("Authorization",a).param("metric","MOCKS")).andExpect(status().isOk()).andExpect(jsonPath("$.mocksCompleted").value(1)).andExpect(jsonPath("$.questionsAttempted").value(0));
        mvc.perform(delete(path).header("Authorization",b)).andExpect(status().isNotFound());
        mvc.perform(delete(path).header("Authorization",a)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/contributions").header("Authorization",a).param("metric","MOCKS")).andExpect(status().isOk()).andExpect(jsonPath("$.mocksCompleted").value(0));
    }
}
