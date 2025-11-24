package com.example.demo.controllers.internal;

import com.example.demo.services.PersonService;
import com.example.demo.dtos.PersonDTO;
import com.example.demo.dtos.PersonDetailsDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/internal/sync")
public class PersonSyncController {

    private final PersonService personService;

    public PersonSyncController(PersonService personService) {
        this.personService = personService;
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<PersonDTO> getPersonForSync(
            @PathVariable UUID userId) {
        PersonDetailsDTO details = personService.findPersonById(userId, false); // avoid recursive device lookups
        PersonDTO dto = new PersonDTO(details.getId(), details.getName(), details.getAddress(),
                details.getAge(), null);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/users/by-name/{name}")
    public ResponseEntity<PersonDTO> getPersonByName(@PathVariable String name) {
        var person = personService.findPersonByName(name);
        if (person == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(person);
    }

    @GetMapping("/people")
    public ResponseEntity<List<PersonDTO>> getAllPeopleForSync() {
        return ResponseEntity.ok(personService.findPersons());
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
