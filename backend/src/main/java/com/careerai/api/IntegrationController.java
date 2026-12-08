package com.careerai.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class IntegrationController {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final ObjectMapper json = new ObjectMapper();
    @Value("${careerai.google-client-id:}") private String googleClientId;
    @Value("${careerai.gemini-api-key:}") private String geminiApiKey;
    @Value("${careerai.gemini-model:gemini-3.8-flash}") private String geminiModel;

    @PostMapping("/auth/google")
    public Map<String,Object> google(@RequestBody Map<String,String> body) throws Exception {
        String token=body.get("credential");
        if(googleClientId.isBlank() || token==null || token.isBlank()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Google sign-in is not configured.");
        String url="https://oauth2.googleapis.com/tokeninfo?id_token="+URLEncoder.encode(token,StandardCharsets.UTF_8);
        HttpRequest request=HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).GET().build();
        HttpResponse<String> response=http.send(request,HttpResponse.BodyHandlers.ofString());
        if(response.statusCode()!=200) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Google token could not be verified.");
        JsonNode claims=json.readTree(response.body());
        String issuer=claims.path("iss").asText();
        boolean validIssuer=issuer.equals("https://accounts.google.com")||issuer.equals("accounts.google.com");
        if(!googleClientId.equals(claims.path("aud").asText()) || !validIssuer || claims.path("exp").asLong(0)<=Instant.now().getEpochSecond() || !claims.path("email_verified").asBoolean(false))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Google token claims are invalid.");
        return Map.of("name",claims.path("name").asText("CareerAI Student"),"email",claims.path("email").asText(),"picture",claims.path("picture").asText(""),"demo",false);
    }

    @PostMapping("/ai/generate")
    public Map<String,String> generate(@RequestBody Map<String,String> body) throws Exception {
        String prompt=body.get("prompt");
        if(prompt==null || prompt.isBlank() || prompt.length()>12000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Prompt must contain 1–12000 characters.");
        if(geminiApiKey.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Gemini is not configured. Set GEMINI_API_KEY in the backend environment.");
        String endpoint="https://generativelanguage.googleapis.com/v1beta/models/"+geminiModel+":generateContent";
        String requestBody=json.writeValueAsString(Map.of("contents",new Object[]{Map.of("parts",new Object[]{Map.of("text",prompt)})},"generationConfig",Map.of("temperature",0.35,"maxOutputTokens",1800)));
        HttpRequest request=HttpRequest.newBuilder(URI.create(endpoint)).timeout(Duration.ofSeconds(45)).header("x-goog-api-key",geminiApiKey).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(requestBody)).build();
        HttpResponse<String> response=http.send(request,HttpResponse.BodyHandlers.ofString());
        if(response.statusCode()<200 || response.statusCode()>=300) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Gemini request failed. Check the API key, model access, and quota.");
        JsonNode root=json.readTree(response.body());
        String text=root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
        if(text.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Gemini returned no text for this request.");
        return Map.of("text",text);
    }
}
