package com.careerai.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class IntegrationController {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final ObjectMapper json;
    private final GoogleIdentityService identities;
    private final CareerProfileRepository profiles;
    @Value("${careerai.gemini-api-key:}") private String geminiApiKey;
    @Value("${careerai.gemini-model:gemini-3.5-flash-lite}") private String geminiModel;
    @Value("${careerai.google-client-id:}") private String googleClientId;

    public IntegrationController(ObjectMapper json, GoogleIdentityService identities, CareerProfileRepository profiles) {
        this.json = json; this.identities = identities; this.profiles = profiles;
    }

    @GetMapping("/config")
    public Map<String,Object> config() {
        boolean googleReady = !googleClientId.isBlank() && !googleClientId.startsWith("your-");
        boolean aiReady = !geminiApiKey.isBlank() && !geminiApiKey.startsWith("your-");
        return Map.of("googleClientId", googleReady ? googleClientId : "", "aiEnabled", aiReady);
    }

    @PostMapping("/auth/google")
    public Map<String,Object> google(@RequestBody Map<String,String> body) {
        JsonNode claims = identities.verify(body.get("credential"));
        String email = claims.path("email").asText();
        CareerProfile profile = profiles.findById(email).orElseGet(() ->
                new CareerProfile(email, claims.path("name").asText("CareerAI Student"), claims.path("picture").asText("")));
        profile.update(claims.path("name").asText("CareerAI Student"), claims.path("picture").asText(""));
        profiles.save(profile);
        return Map.of("name", profile.getName(), "email", profile.getEmail(), "picture", profile.getPicture() == null ? "" : profile.getPicture());
    }

    @PostMapping("/ai/generate")
    public Map<String,String> generate(@RequestHeader(value="Authorization", required=false) String auth,
            @RequestBody Map<String,String> body) throws Exception {
        identities.verifyAuthorization(auth);
        String prompt = body.get("prompt");
        if (prompt == null || prompt.isBlank() || prompt.length() > 12000)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Prompt must contain 1–12000 characters.");
        if (geminiApiKey.isBlank() || geminiApiKey.startsWith("your-"))
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "AI coaching is not configured yet.");
        String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/" + geminiModel + ":generateContent";
        String requestBody = json.writeValueAsString(Map.of(
                "contents", new Object[]{Map.of("parts", new Object[]{Map.of("text", prompt)})},
                "generationConfig", Map.of("temperature", 0.35, "maxOutputTokens", 1800)));
        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint)).timeout(Duration.ofSeconds(45))
                .header("x-goog-api-key", geminiApiKey).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody)).build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300)
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI request failed. Check the configured Gemini key and model.");
        JsonNode root = json.readTree(response.body());
        String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
        if (text.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI returned no response.");
        return Map.of("text", text);
    }
}
