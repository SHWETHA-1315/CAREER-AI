package com.careerai.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Service
public class GoogleIdentityService {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final ObjectMapper json;
    @Value("${careerai.google-client-id:}") private String googleClientId;

    public GoogleIdentityService(ObjectMapper json) { this.json = json; }

    public JsonNode verify(String token) {
        if (googleClientId.isBlank() || googleClientId.startsWith("your-")) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Google sign-in is not configured yet.");
        }
        if (token == null || token.isBlank() || token.length() > 10000) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in with Google to continue.");
        }
        try {
            String url = "https://oauth2.googleapis.com/tokeninfo?id_token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).GET().build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Google sign-in expired. Please sign in again.");
            JsonNode claims = json.readTree(response.body());
            String issuer = claims.path("iss").asText();
            boolean validIssuer = issuer.equals("https://accounts.google.com") || issuer.equals("accounts.google.com");
            if (!googleClientId.equals(claims.path("aud").asText()) || !validIssuer ||
                    claims.path("exp").asLong(0) <= System.currentTimeMillis() / 1000 ||
                    !claims.path("email_verified").asBoolean(false) || claims.path("email").asText().isBlank()) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Google identity could not be verified.");
            }
            return claims;
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Google sign-in could not be verified. Try again.");
        }
    }

    public JsonNode verifyAuthorization(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in with Google to continue.");
        }
        return verify(authorization.substring(7).trim());
    }
}
