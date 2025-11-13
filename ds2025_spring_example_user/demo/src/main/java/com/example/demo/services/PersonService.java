package com.example.demo.services;

import com.example.demo.clients.DeviceClient;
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
    private final ObjectProvider<HttpServletRequest> requestProvider;

    public PersonService(PersonRepository personRepository, DeviceClient deviceClient,
            ObjectProvider<HttpServletRequest> requestProvider) {
        this.personRepository = personRepository;
        this.deviceClient = deviceClient;
        this.requestProvider = requestProvider;
    }

    @Transactional(readOnly = true)
    public List<PersonDTO> findPersons() {
        return personRepository.findAll().stream()
                .map(PersonBuilder::toPersonDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PersonDetailsDTO findPersonById(UUID id) {
        Person person = getPersonOrThrow(id);
        return PersonBuilder.toPersonDetailsDTO(person);
    }

    @Transactional(readOnly = true)
    public List<DeviceSummaryDTO> findDevicesForPerson(UUID personId) {
        getPersonOrThrow(personId); // ensure person exists
        return deviceClient.getDevicesForUser(personId, getAuthorizationHeader());
    }

    @Transactional
    public UUID insert(PersonDetailsDTO personDTO) {
        Person person = PersonBuilder.toEntity(personDTO);
        Person saved = personRepository.save(person);
        LOGGER.debug("Person with id {} was inserted in db", saved.getId());
        return saved.getId();
    }

    @Transactional
    public void delete(UUID id) {
        Person person = getPersonOrThrow(id);

        Set<UUID> deviceIds = Set.copyOf(person.getDeviceIds());
        String authHeader = getAuthorizationHeader();
        deviceIds.forEach(deviceId -> deviceClient.unassignDevice(deviceId, authHeader));

        personRepository.delete(person);
        LOGGER.debug("Person with id {} was deleted from db", id);
    }

    @Transactional
    public UUID update(PersonDetailsDTO personDTO) {
        Person person = getPersonOrThrow(personDTO.getId());

        person.setName(personDTO.getName());
        person.setAddress(personDTO.getAddress());
        person.setAge(personDTO.getAge());

        Person updatedPerson = personRepository.save(person);
        LOGGER.debug("Person with id {} was updated in db", updatedPerson.getId());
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
        return updatedPerson.getId();
    }

    @Transactional
    public PersonDetailsDTO assignDevice(UUID personId, UUID deviceId) {
        Person person = getPersonOrThrow(personId);

        deviceClient.assignDevice(deviceId, personId, getAuthorizationHeader());
        removeDeviceFromOtherUsers(deviceId, personId);
        person.getDeviceIds().add(deviceId);

        Person saved = personRepository.save(person);
        return PersonBuilder.toPersonDetailsDTO(saved);
    }

    @Transactional
    public PersonDetailsDTO unassignDevice(UUID personId, UUID deviceId) {
        Person person = getPersonOrThrow(personId);

        deviceClient.unassignDevice(deviceId, getAuthorizationHeader());
        person.getDeviceIds().remove(deviceId);

        Person saved = personRepository.save(person);
        return PersonBuilder.toPersonDetailsDTO(saved);
    }

    @Transactional
    public void synchronizeAssignment(UUID personId, UUID deviceId) {
        Person person = getPersonOrThrow(personId);
        removeDeviceFromOtherUsers(deviceId, personId);

        if (person.getDeviceIds().add(deviceId)) {
            personRepository.save(person);
        }
    }

    @Transactional
    public void synchronizeUnassignment(UUID personId, UUID deviceId) {
        personRepository.findById(personId).ifPresent(existing -> {
            if (existing.getDeviceIds().remove(deviceId)) {
                personRepository.save(existing);
            }
        });
    }

    @Transactional
    public void removeDeviceFromAllUsers(UUID deviceId) {
        List<Person> owners = personRepository.findAllByDeviceId(deviceId);
        if (!owners.isEmpty()) {
            owners.forEach(owner -> owner.getDeviceIds().remove(deviceId));
            personRepository.saveAll(owners);
        }
    }

    private Person getPersonOrThrow(UUID id) {
        return personRepository.findById(id).orElseThrow(() -> {
            LOGGER.error("Person with id {} was not found in db", id);
            return new ResourceNotFoundException(Person.class.getSimpleName() + " with id: " + id);
        });
    }

    private void removeDeviceFromOtherUsers(UUID deviceId, UUID currentOwnerId) {
        List<Person> previousOwners = personRepository.findAllByDeviceId(deviceId).stream()
                .filter(owner -> !owner.getId().equals(currentOwnerId))
                .collect(Collectors.toList());

        if (!previousOwners.isEmpty()) {
            previousOwners.forEach(owner -> owner.getDeviceIds().remove(deviceId));
            personRepository.saveAll(previousOwners);
        }
    }

    private String getAuthorizationHeader() {
        HttpServletRequest currentRequest = requestProvider.getIfAvailable();
        if (currentRequest == null) {
            return null;
        }
        return currentRequest.getHeader("Authorization");
    }
}
