package com.example.demo.clients;

import com.example.demo.dtos.DeviceSummaryDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Component
public class DeviceClient {

    private final RestTemplate restTemplate;

    @Value("${external.device-service.base-url:http://device-service:8082}")
    private String deviceServiceBaseUrl;

    public DeviceClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public void assignDevice(UUID deviceId, UUID userId, String authHeader) {
        HttpEntity<Void> request = new HttpEntity<>(buildHeaders(authHeader));
        restTemplate.exchange(
                deviceServiceBaseUrl + "/devices/" + deviceId + "/assign/" + userId,
                HttpMethod.PUT,
                request,
                Void.class);
    }

    public void unassignDevice(UUID deviceId, String authHeader) {
        HttpEntity<Void> request = new HttpEntity<>(buildHeaders(authHeader));
        restTemplate.exchange(
                deviceServiceBaseUrl + "/devices/" + deviceId + "/assign",
                HttpMethod.DELETE,
                request,
                Void.class);
    }

    public List<DeviceSummaryDTO> getDevicesForUser(UUID userId, String authHeader) {
        HttpEntity<Void> request = new HttpEntity<>(buildHeaders(authHeader));
        ResponseEntity<DeviceSummaryDTO[]> response = restTemplate.exchange(
                deviceServiceBaseUrl + "/devices/user/" + userId,
                HttpMethod.GET,
                request,
                DeviceSummaryDTO[].class);

        DeviceSummaryDTO[] body = response.getBody();
        if (body == null || body.length == 0) {
            return List.of();
        }

        return Arrays.asList(body);
    }

    public DeviceSummaryDTO getDevice(UUID deviceId, String authHeader) {
        HttpEntity<Void> request = new HttpEntity<>(buildHeaders(authHeader));
        ResponseEntity<DeviceSummaryDTO> response = restTemplate.exchange(
                deviceServiceBaseUrl + "/devices/" + deviceId,
                HttpMethod.GET,
                request,
                DeviceSummaryDTO.class);
        return response.getBody();
    }

    private HttpHeaders buildHeaders(String authHeader) {
        HttpHeaders headers = new HttpHeaders();
        if (authHeader != null && !authHeader.isBlank()) {
            headers.set(HttpHeaders.AUTHORIZATION, authHeader);
        }
        return headers;
    }
}
