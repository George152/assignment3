package com.example.demo.clients;

import com.example.demo.handlers.exceptions.model.CustomException;
import com.example.demo.handlers.exceptions.model.ResourceNotFoundException;
import com.example.demo.dtos.PersonDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.UUID;

@Component
public class UserClient {

    private final RestTemplate restTemplate;

    @Value("${external.user-service.base-url:http://user-service:8081}")
    private String userServiceBaseUrl;

    public UserClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public PersonDTO getPerson(UUID userId, String authHeader) {
        try {
            ResponseEntity<PersonDTO> response = restTemplate.exchange(
                    userServiceBaseUrl + "/internal/sync/users/" + userId,
                    HttpMethod.GET,
                    buildEntity(authHeader),
                    PersonDTO.class);
            return response.getBody();
        } catch (HttpStatusCodeException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ResourceNotFoundException("User with id: " + userId);
            }
            throw new CustomException(
                    "Unable to validate user with id: " + userId,
                    HttpStatus.BAD_GATEWAY,
                    "User",
                    List.of("User service responded with status: " + ex.getStatusCode().value()));
        } catch (ResourceAccessException ex) {
            throw new CustomException(
                    "User service is unavailable",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "User",
                    List.of(ex.getMessage()));
        }
    }

    public void syncAssignment(UUID userId, UUID deviceId, String authHeader) {
        sendSyncRequest("/internal/sync/users/" + userId + "/devices/" + deviceId,
                HttpMethod.PUT,
                authHeader,
                true);
    }

    public void syncUnassignment(UUID userId, UUID deviceId, String authHeader) {
        sendSyncRequest("/internal/sync/users/" + userId + "/devices/" + deviceId,
                HttpMethod.DELETE,
                authHeader,
                false);
    }

    public void syncRemoveDevice(UUID deviceId, String authHeader) {
        sendSyncRequest("/internal/sync/devices/" + deviceId,
                HttpMethod.DELETE,
                authHeader,
                false);
    }

    public List<PersonDTO> getAllPeople(String authHeader) {
        try {
            ResponseEntity<List<PersonDTO>> response = restTemplate.exchange(
                    userServiceBaseUrl + "/internal/sync/people",
                    HttpMethod.GET,
                    buildEntity(authHeader),
                    new ParameterizedTypeReference<List<PersonDTO>>() {});
            return response.getBody();
        } catch (HttpStatusCodeException ex) {
            throw new CustomException(
                    "Unable to retrieve users from user service",
                    HttpStatus.BAD_GATEWAY,
                    "User",
                    List.of("User service responded with status: " + ex.getStatusCode().value()));
        } catch (ResourceAccessException ex) {
            throw new CustomException(
                    "User service is unavailable",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "User",
                    List.of(ex.getMessage()));
        }
    }

    private void sendSyncRequest(String path, HttpMethod method, String authHeader, boolean failOnNotFound) {
        try {
            restTemplate.exchange(
                    userServiceBaseUrl + path,
                    method,
                    buildEntity(authHeader),
                    Void.class);
        } catch (HttpStatusCodeException ex) {
            if (!failOnNotFound && ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                return;
            }
            throw new CustomException(
                    "Unable to synchronize device ownership",
                    HttpStatus.BAD_GATEWAY,
                    "User",
                    List.of("User service responded with status: " + ex.getStatusCode().value()));
        } catch (ResourceAccessException ex) {
            throw new CustomException(
                    "User service is unavailable",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "User",
                    List.of(ex.getMessage()));
        }
    }

    private HttpEntity<Void> buildEntity(String authHeader) {
        HttpHeaders headers = new HttpHeaders();
        if (authHeader != null && !authHeader.isBlank()) {
            headers.set(HttpHeaders.AUTHORIZATION, authHeader);
        }
        return new HttpEntity<>(headers);
    }
}
