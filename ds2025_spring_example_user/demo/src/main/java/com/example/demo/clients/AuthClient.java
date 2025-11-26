package com.example.demo.clients;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Component
public class AuthClient {

    private final RestTemplate restTemplate;

    @Value("${external.auth-service.base-url:http://auth-service:8083}")
    private String authServiceBaseUrl;

    public AuthClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public void createUserIfMissing(String username, String rawPassword) {
        Map<String, String> payload = new HashMap<>();
        payload.put("username", username);
        payload.put("password", rawPassword);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, String>> entity = new HttpEntity<>(payload, headers);
        restTemplate.exchange(authServiceBaseUrl + "/auth/internal/sync-user", HttpMethod.POST, entity, Void.class);
    }

    public void deleteUser(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Void> entity = new HttpEntity<>(headers);
        restTemplate.exchange(authServiceBaseUrl + "/auth/users/" + username, HttpMethod.DELETE, entity, Void.class);
    }
}
