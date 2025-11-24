package com.example.demo.services;

import com.example.demo.clients.DeviceClient;
import com.example.demo.clients.AuthClient;
import com.example.demo.dtos.DeviceSummaryDTO;
import com.example.demo.dtos.PersonDTO;
import com.example.demo.dtos.PersonDetailsDTO;
import com.example.demo.dtos.builders.PersonBuilder;
import com.example.demo.entities.Person;
import com.example.demo.handlers.exceptions.model.ResourceNotFoundException;
import com.example.demo.repositories.PersonRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PersonService {
    private static final Logger LOGGER = LoggerFactory.getLogger(PersonService.class);

    private final PersonRepository personRepository;
    private final DeviceClient deviceClient;
    private final AuthClient authClient;
    private final ObjectProvider<HttpServletRequest> requestProvider;
    private final org.springframework.amqp.rabbit.core.RabbitTemplate rabbitTemplate;

    public PersonService(PersonRepository personRepository, DeviceClient deviceClient,
            AuthClient authClient,
            ObjectProvider<HttpServletRequest> requestProvider,
            org.springframework.amqp.rabbit.core.RabbitTemplate rabbitTemplate) {
        this.personRepository = personRepository;
        this.deviceClient = deviceClient;
        this.authClient = authClient;
        this.requestProvider = requestProvider;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Transactional(readOnly = true)
    public List<PersonDTO> findPersons() {
        return personRepository.findAll().stream()
                .map(PersonBuilder::toPersonDTO)
                .peek(dto -> dto.setDeviceIds(fetchAssignedDeviceIds(dto.getId())))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PersonDetailsDTO findPersonById(UUID id) {
        return findPersonById(id, true);
    }

    @Transactional(readOnly = true)
    public PersonDTO findPersonByName(String name) {
        return personRepository.findFirstByName(name)
                .map(PersonBuilder::toPersonDTO)
                .map(dto -> {
                    dto.setDeviceIds(fetchAssignedDeviceIds(dto.getId()));
                    return dto;
                })
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<DeviceSummaryDTO> findDevicesForPerson(UUID personId) {
        getPersonOrThrow(personId); // ensure person exists
        return deviceClient.getDevicesForUser(personId, getAuthorizationHeader());
    }

    @Transactional
    public UUID insert(PersonDetailsDTO personDTO) {
        ensureAuthUser(personDTO.getName());
        Person person = PersonBuilder.toEntity(personDTO);
        Person saved = personRepository.save(person);
        LOGGER.debug("Person with id {} was inserted in db", saved.getId());

        // Sync
        try {
            com.example.demo.dtos.SyncUserDTO syncDTO = new com.example.demo.dtos.SyncUserDTO("CREATE", saved.getId(),
                    saved.getName());
            rabbitTemplate.convertAndSend(com.example.demo.config.RabbitMQConfig.SYNC_EXCHANGE, "", syncDTO);
        } catch (Exception e) {
            LOGGER.error("Failed to send sync message", e);
        }

        return saved.getId();
    }

    @Transactional
    public void delete(UUID id) {
        Person person = getPersonOrThrow(id);

        Set<UUID> deviceIds = deviceClient.getDevicesForUser(id, getAuthorizationHeader()).stream()
                .map(DeviceSummaryDTO::getId)
                .collect(Collectors.toSet());
        String authHeader = getAuthorizationHeader();
        deviceIds.forEach(deviceId -> deviceClient.unassignDevice(deviceId, authHeader));

        personRepository.delete(person);
        // Also remove from auth service
        try {
            authClient.deleteUser(person.getName());
        } catch (Exception ex) {
            LOGGER.warn("Failed to delete auth user {} during person deletion: {}", person.getName(), ex.getMessage());
        }
        LOGGER.debug("Person with id {} was deleted from db", id);

        // Sync
        try {
            com.example.demo.dtos.SyncUserDTO syncDTO = new com.example.demo.dtos.SyncUserDTO("DELETE", id,
                    person.getName());
            rabbitTemplate.convertAndSend(com.example.demo.config.RabbitMQConfig.SYNC_EXCHANGE, "", syncDTO);
        } catch (Exception e) {
            LOGGER.error("Failed to send sync message", e);
        }
    }

    @Transactional
    public UUID update(PersonDetailsDTO personDTO) {
        Person person = getPersonOrThrow(personDTO.getId());

        person.setName(personDTO.getName());
        person.setAddress(personDTO.getAddress());
        person.setAge(personDTO.getAge());

        Person updatedPerson = personRepository.save(person);
        LOGGER.debug("Person with id {} was updated in db", updatedPerson.getId());

        // Sync
        try {
            com.example.demo.dtos.SyncUserDTO syncDTO = new com.example.demo.dtos.SyncUserDTO("UPDATE",
                    updatedPerson.getId(), updatedPerson.getName());
            rabbitTemplate.convertAndSend(com.example.demo.config.RabbitMQConfig.SYNC_EXCHANGE, "", syncDTO);
        } catch (Exception e) {
            LOGGER.error("Failed to send sync message", e);
        }

        return updatedPerson.getId();
    }

    @Transactional
    public UUID partialUpdate(UUID id, PersonDetailsDTO personDTO) {
        Person person = getPersonOrThrow(id);

        if (personDTO.getName() != null && !personDTO.getName().isBlank()) {
            person.setName(personDTO.getName());
        }
        if (personDTO.getAddress() != null && !personDTO.getAddress().isBlank()) {
            person.setAddress(personDTO.getAddress());
        }
        if (personDTO.getAge() != null && personDTO.getAge() >= 0) {
            person.setAge(personDTO.getAge());
        }

        Person updatedPerson = personRepository.save(person);
        LOGGER.debug("Person with id {} was partially updated in db", updatedPerson.getId());

        // Sync
        try {
            com.example.demo.dtos.SyncUserDTO syncDTO = new com.example.demo.dtos.SyncUserDTO("UPDATE",
                    updatedPerson.getId(), updatedPerson.getName());
            rabbitTemplate.convertAndSend(com.example.demo.config.RabbitMQConfig.SYNC_EXCHANGE, "", syncDTO);
        } catch (Exception e) {
            LOGGER.error("Failed to send sync message", e);
        }

        return updatedPerson.getId();
    }

    @Transactional
    public PersonDetailsDTO assignDevice(UUID personId, UUID deviceId) {
        Person person = getPersonOrThrow(personId);

        deviceClient.assignDevice(deviceId, personId, getAuthorizationHeader());
        return findPersonById(person.getId());
    }

    @Transactional
    public PersonDetailsDTO unassignDevice(UUID personId, UUID deviceId) {
        Person person = getPersonOrThrow(personId);

        deviceClient.unassignDevice(deviceId, getAuthorizationHeader());
        return findPersonById(person.getId());
    }

    @Transactional
    public void synchronizeAssignment(UUID personId, UUID deviceId) {
        getPersonOrThrow(personId); // device ownership is tracked in device-service
    }

    @Transactional
    public void synchronizeUnassignment(UUID personId, UUID deviceId) {
        getPersonOrThrow(personId);
    }

    @Transactional
    public void removeDeviceFromAllUsers(UUID deviceId) {
        // device-service holds the assignment source of truth; nothing to do locally
    }

    private Person getPersonOrThrow(UUID id) {
        return personRepository.findById(id).orElseThrow(() -> {
            LOGGER.error("Person with id {} was not found in db", id);
            return new ResourceNotFoundException(Person.class.getSimpleName() + " with id: " + id);
        });
    }

    private String getAuthorizationHeader() {
        HttpServletRequest currentRequest = requestProvider.getIfAvailable();
        if (currentRequest == null) {
            return null;
        }
        return currentRequest.getHeader("Authorization");
    }

    private Set<UUID> fetchAssignedDeviceIds(UUID personId) {
        return deviceClient.getDevicesForUser(personId, getAuthorizationHeader()).stream()
                .map(DeviceSummaryDTO::getId)
                .collect(Collectors.toSet());
    }

    @Transactional(readOnly = true)
    public PersonDetailsDTO findPersonById(UUID id, boolean includeDevices) {
        Person person = getPersonOrThrow(id);
        PersonDetailsDTO details = PersonBuilder.toPersonDetailsDTO(person);
        if (includeDevices) {
            details.setDeviceIds(fetchAssignedDeviceIds(id));
        }
        return details;
    }

    private void ensureAuthUser(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        try {
            authClient.createUserIfMissing(username.trim(), "parola");
        } catch (Exception ex) {
            LOGGER.warn("Failed to sync user {} to auth service: {}", username, ex.getMessage());
        }
    }
}
