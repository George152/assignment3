package com.example.demo.services;

import com.example.demo.clients.UserClient;
import com.example.demo.dtos.PersonDTO;
import com.example.demo.entities.PersonSnapshot;
import com.example.demo.handlers.exceptions.model.CustomException;
import com.example.demo.handlers.exceptions.model.ResourceNotFoundException;
import com.example.demo.repositories.PersonSnapshotRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PersonCacheService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PersonCacheService.class);

    private final PersonSnapshotRepository snapshotRepository;
    private final UserClient userClient;

    public PersonCacheService(PersonSnapshotRepository snapshotRepository, UserClient userClient) {
        this.snapshotRepository = snapshotRepository;
        this.userClient = userClient;
    }

    /**
     * Ensures a user is known locally. If user-service is up, fetch fresh data and cache it.
     * If it is down, fall back to the cached snapshot. If the user truly does not exist,
     * propagate a 404.
     */
    @Transactional
    public PersonSnapshot ensurePersonAvailable(UUID userId, String authHeader) {
        try {
            PersonDTO dto = userClient.getPerson(userId, authHeader);
            return upsert(dto);
        } catch (ResourceNotFoundException notFound) {
            throw notFound;
        } catch (CustomException ex) {
            if (ex.getStatus() == HttpStatus.SERVICE_UNAVAILABLE) {
                return snapshotRepository.findById(userId)
                        .orElseThrow(() -> ex);
            }
            throw ex;
        }
    }

    @Transactional
    public void refreshAll(String authHeader) {
        try {
            List<PersonDTO> persons = userClient.getAllPeople(authHeader);
            persons.forEach(this::upsert);
        } catch (CustomException ex) {
            if (ex.getStatus() == HttpStatus.SERVICE_UNAVAILABLE) {
                LOGGER.warn("User service unavailable while refreshing person cache. Will retry later.");
                return;
            }
            throw ex;
        }
    }

    @Transactional
    public PersonSnapshot upsert(PersonDTO dto) {
        PersonSnapshot snapshot = snapshotRepository.findById(dto.getId())
                .orElseGet(() -> new PersonSnapshot(dto.getId(), dto.getName(), dto.getAddress(), dto.getAge(),
                        Instant.now()));
        snapshot.setName(dto.getName());
        snapshot.setAddress(dto.getAddress());
        snapshot.setAge(dto.getAge());
        snapshot.setLastSyncedAt(Instant.now());
        return snapshotRepository.save(snapshot);
    }

    public Optional<PersonSnapshot> find(UUID id) {
        return snapshotRepository.findById(id);
    }
}
