package com.example.demo.services;

import com.example.demo.clients.UserClient;
import com.example.demo.entities.Device;
import com.example.demo.entities.DeviceAssignment;
import com.example.demo.handlers.exceptions.model.CustomException;
import com.example.demo.repositories.DeviceAssignmentRepository;
import com.example.demo.repositories.DeviceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class SyncScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(SyncScheduler.class);

    private final DeviceAssignmentRepository assignmentRepository;
    private final DeviceRepository deviceRepository;
    private final PersonCacheService personCacheService;
    private final UserClient userClient;

    public SyncScheduler(DeviceAssignmentRepository assignmentRepository,
            DeviceRepository deviceRepository,
            PersonCacheService personCacheService,
            UserClient userClient) {
        this.assignmentRepository = assignmentRepository;
        this.deviceRepository = deviceRepository;
        this.personCacheService = personCacheService;
        this.userClient = userClient;
    }

    @Scheduled(initialDelayString = "${sync.person-cache.initial-delay-ms:15000}", fixedDelayString = "${sync.person-cache.delay-ms:60000}")
    public void refreshPersonCache() {
        LOGGER.debug("Refreshing person cache from user service");
        personCacheService.refreshAll(null);
    }

    @Scheduled(initialDelayString = "${sync.assignments.initial-delay-ms:20000}", fixedDelayString = "${sync.assignments.delay-ms:45000}")
    public void resyncAssignments() {
        List<DeviceAssignment> assignments = assignmentRepository.findAll();
        Set<UUID> assignedDeviceIds = assignments.stream()
                .map(a -> a.getDevice().getId())
                .collect(Collectors.toSet());

        assignments.forEach(assignment -> {
            try {
                userClient.syncAssignment(assignment.getUserId(), assignment.getDevice().getId(), null);
            } catch (CustomException ex) {
                LOGGER.debug("Sync assignment failed for device {} -> user {}: {}", assignment.getDevice().getId(),
                        assignment.getUserId(), ex.getMessage());
            }
        });

        // Ensure unassigned devices are cleared on the user service side
        List<Device> devices = deviceRepository.findAll();
        devices.stream()
                .map(Device::getId)
                .filter(id -> !assignedDeviceIds.contains(id))
                .forEach(deviceId -> {
                    try {
                        userClient.syncRemoveDevice(deviceId, null);
                    } catch (CustomException ex) {
                        LOGGER.debug("Sync remove failed for device {}: {}", deviceId, ex.getMessage());
                    }
                });
    }
}
