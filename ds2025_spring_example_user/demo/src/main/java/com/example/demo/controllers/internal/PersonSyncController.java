package com.example.demo.controllers.internal;

import com.example.demo.services.PersonService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/internal/sync")
public class PersonSyncController {

    private final PersonService personService;

    public PersonSyncController(PersonService personService) {
        this.personService = personService;
    }

    @PutMapping("/users/{userId}/devices/{deviceId}")
    public ResponseEntity<Void> synchronizeAssignment(
            @PathVariable UUID userId,
            @PathVariable UUID deviceId) {
        personService.synchronizeAssignment(userId, deviceId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/users/{userId}/devices/{deviceId}")
    public ResponseEntity<Void> synchronizeUnassignment(
            @PathVariable UUID userId,
            @PathVariable UUID deviceId) {
        personService.synchronizeUnassignment(userId, deviceId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/devices/{deviceId}")
    public ResponseEntity<Void> removeDeviceReferences(@PathVariable UUID deviceId) {
        personService.removeDeviceFromAllUsers(deviceId);
        return ResponseEntity.noContent().build();
    }
}
