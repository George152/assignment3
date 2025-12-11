package com.example.demo.controllers;

import com.example.demo.dtos.DeviceSummaryDTO;
import com.example.demo.dtos.PersonDTO;
import com.example.demo.dtos.PersonDetailsDTO;
import com.example.demo.services.PersonService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/people")
@Validated
public class PersonController {

    private final PersonService personService;

    public PersonController(PersonService personService) {
        this.personService = personService;
    }

    @GetMapping
    public ResponseEntity<List<PersonDTO>> getPeople() {
        return ResponseEntity.ok(personService.findPersons());
    }

    @PostMapping
    public ResponseEntity<Void> create(@Valid @RequestBody PersonDetailsDTO person) {
        UUID id = personService.insert(person);
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
        return ResponseEntity.created(location).build(); // 201 + Location header
    }

    @GetMapping("/{id}")
    public ResponseEntity<PersonDetailsDTO> getPerson(@PathVariable UUID id) {
        return ResponseEntity.ok(personService.findPersonById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updatePerson(@PathVariable UUID id, @Valid @RequestBody PersonDetailsDTO person) {
        person.setId(id); // Ensure the path variable ID is used
        personService.update(person);
        return ResponseEntity.noContent().build(); // 204 No Content
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePerson(@PathVariable UUID id) {
        personService.delete(id);
        return ResponseEntity.noContent().build(); // 204 No Content
    }

    @PatchMapping("/{id}")
    public ResponseEntity<PersonDetailsDTO> partialUpdatePerson(
            @PathVariable UUID id,
            @RequestBody PersonDetailsDTO person) {

        UUID updatedId = personService.partialUpdate(id, person);
        PersonDetailsDTO updatedPerson = personService.findPersonById(updatedId);

        return ResponseEntity.ok(updatedPerson);
    }

    @GetMapping("/{id}/devices")
    public ResponseEntity<List<DeviceSummaryDTO>> getDevicesForPerson(@PathVariable UUID id) {
        return ResponseEntity.ok(personService.findDevicesForPerson(id));
    }

    @PutMapping("/{id}/devices/{deviceId}")
    public ResponseEntity<PersonDetailsDTO> assignDevice(@PathVariable UUID id, @PathVariable UUID deviceId) {
        return ResponseEntity.ok(personService.assignDevice(id, deviceId));
    }

    @DeleteMapping("/{id}/devices/{deviceId}")
    public ResponseEntity<PersonDetailsDTO> unassignDevice(@PathVariable UUID id, @PathVariable UUID deviceId) {
        return ResponseEntity.ok(personService.unassignDevice(id, deviceId));
    }

}
