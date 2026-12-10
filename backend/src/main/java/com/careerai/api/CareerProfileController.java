package com.careerai.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController
@RequestMapping("/api")
public class CareerProfileController {
    private final GoogleIdentityService identities;
    private final CareerProfileRepository profiles;
    private final ResumeAnalysisRepository resumes;
    private final RoadmapRepository roadmaps;
    private final ObjectMapper json;

    public CareerProfileController(GoogleIdentityService identities, CareerProfileRepository profiles,
            ResumeAnalysisRepository resumes, RoadmapRepository roadmaps, ObjectMapper json) {
        this.identities = identities; this.profiles = profiles; this.resumes = resumes;
        this.roadmaps = roadmaps; this.json = json;
    }

    @GetMapping("/profile")
    public Map<String,Object> profile(@RequestHeader(value="Authorization", required=false) String auth) {
        JsonNode claims = identities.verifyAuthorization(auth);
        String email = claims.path("email").asText();
        CareerProfile profile = profiles.findById(email).orElseGet(() ->
                profiles.save(new CareerProfile(email, claims.path("name").asText("CareerAI Student"), claims.path("picture").asText(""))));
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("user", Map.of("name", profile.getName(), "email", profile.getEmail(), "picture", profile.getPicture() == null ? "" : profile.getPicture()));
        resumes.findFirstByOwnerEmailOrderByCreatedAtDesc(email).ifPresent(record -> result.put("analysis", resumePayload(record)));
        roadmaps.findById(email).ifPresent(record -> result.put("roadmap", Map.of(
                "goals", read(record.getGoalsJson(), List.class), "completed", read(record.getCompletedJson(), List.class))));
        return result;
    }

    @PutMapping("/roadmap")
    public Map<String,Object> saveRoadmap(@RequestHeader(value="Authorization", required=false) String auth,
            @RequestBody Map<String,Object> body) {
        String email = identities.verifyAuthorization(auth).path("email").asText();
        Object goals = body.getOrDefault("goals", List.of());
        Object completed = body.getOrDefault("completed", List.of());
        if (!(goals instanceof List<?> list) || list.size() > 30 ||
                !(completed instanceof List<?> done) || done.size() > 30 || list.size() != done.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Roadmap must have matching goal and completion lists.");
        }
        String goalsJson = write(goals), doneJson = write(completed);
        RoadmapRecord record = roadmaps.findById(email).orElseGet(() -> new RoadmapRecord(email, goalsJson, doneJson));
        record.update(goalsJson, doneJson);
        roadmaps.save(record);
        return Map.of("saved", true);
    }

    private Map<String,Object> resumePayload(ResumeAnalysisRecord record) {
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("id", record.getId().toString()); result.put("filename", record.getFilename());
        result.put("score", record.getScore()); result.put("skills", read(record.getSkillsJson(), List.class));
        result.put("missing", read(record.getMissingJson(), List.class)); result.put("roles", read(record.getRolesJson(), List.class));
        result.put("issues", read(record.getIssuesJson(), List.class)); result.put("draft", record.getDraft());
        result.put("createdAt", record.getCreatedAt().toString());
        return result;
    }
    private String write(Object value) {
        try { return json.writeValueAsString(value); }
        catch (Exception ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid profile data."); }
    }
    private Object read(String value, Class<?> type) {
        try { return json.readValue(value, json.getTypeFactory().constructType(type)); }
        catch (Exception ex) { return List.of(); }
    }
}
