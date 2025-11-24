package com.example.demo.services;

import com.example.demo.clients.UserClient;
import com.example.demo.dtos.DeviceDTO;
import com.example.demo.dtos.DeviceDetailsDTO;
import com.example.demo.dtos.builders.DeviceBuilder;
import com.example.demo.entities.Device;
import com.example.demo.entities.DeviceAssignment;
import com.example.demo.entities.PersonSnapshot;
import com.example.demo.handlers.exceptions.model.ResourceNotFoundException;
import com.example.demo.handlers.exceptions.model.CustomException;
import com.example.demo.repositories.DeviceAssignmentRepository;
import com.example.demo.repositories.DeviceRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DeviceService {

    private static final Logger LOGGER = LoggerFactory.getLogger(DeviceService.class);

    private final DeviceRepository deviceRepository;
    private final DeviceAssignmentRepository assignmentRepository;
    private final UserClient userClient;
    private final PersonCacheService personCacheService;
    private final ObjectProvider<HttpServletRequest> requestProvider;
    private final org.springframework.amqp.rabbit.core.RabbitTemplate rabbitTemplate;

    public DeviceService(DeviceRepository deviceRepository,
            DeviceAssignmentRepository assignmentRepository,
            UserClient userClient,
            PersonCacheService personCacheService,
            ObjectProvider<HttpServletRequest> requestProvider,
            org.springframework.amqp.rabbit.core.RabbitTemplate rabbitTemplate) {
        this.deviceRepository = deviceRepository;
        this.assignmentRepository = assignmentRepository;
        this.userClient = userClient;
        this.personCacheService = personCacheService;
        this.requestProvider = requestProvider;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Transactional(readOnly = true)
    public List<DeviceDTO> findDevices() {
        List<Device> devices = deviceRepository.findAll();
        Map<UUID, UUID> assignments = assignmentRepository.findAll().stream()
                .collect(Collectors.toMap(a -> a.getDevice().getId(), DeviceAssignment::getUserId));

        return devices.stream()
                .map(device -> DeviceBuilder.toDeviceDTO(device, assignments.get(device.getId())))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<DeviceDTO> findDevicesByUser(UUID userId) {
        return assignmentRepository.findAllByUserId(userId).stream()
                .map(assignment -> DeviceBuilder.toDeviceDTO(assignment.getDevice(), assignment.getUserId()))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DeviceDetailsDTO findDeviceById(UUID id) {
        Device device = deviceRepository.findById(id)
                .orElseThrow(() -> {
                    LOGGER.error("Device with id {} was not found in db", id);
                    return new ResourceNotFoundException(Device.class.getSimpleName() + " with id: " + id);
                });

        UUID assignedUserId = assignmentRepository.findByDeviceId(id)
                .map(DeviceAssignment::getUserId)
                .orElse(null);

        return DeviceBuilder.toDeviceDetailsDTO(device, assignedUserId);
    }

    @Transactional
    public UUID insert(DeviceDetailsDTO deviceDTO) {
        Device device = DeviceBuilder.toEntity(deviceDTO);
        Device saved = deviceRepository.save(device);

        if (deviceDTO.getUserId() != null) {
            assignInternal(saved, deviceDTO.getUserId());
        }

        LOGGER.debug("Device with id {} was inserted in db", saved.getId());

        // Sync
        try {
            com.example.demo.dtos.SyncDeviceDTO syncDTO = new com.example.demo.dtos.SyncDeviceDTO("CREATE",
                    saved.getId(), saved.getMaxConsumption(), deviceDTO.getUserId());
            rabbitTemplate.convertAndSend(com.example.demo.config.RabbitMQConfig.SYNC_EXCHANGE, "", syncDTO);
        } catch (Exception e) {
            LOGGER.error("Failed to send sync message", e);
        }

        return saved.getId();
    }

    @Transactional
    public void delete(UUID id) {
        Device device = deviceRepository.findById(id)
                .orElseThrow(() -> {
                    LOGGER.error("Device with id {} was not found in db", id);
                    return new ResourceNotFoundException(Device.class.getSimpleName() + " with id: " + id);
                });

        assignmentRepository.findByDeviceId(id).ifPresent(assignmentRepository::delete);
        deviceRepository.delete(device);
        try {
            userClient.syncRemoveDevice(id, getAuthorizationHeader());
        } catch (CustomException ex) {
            if (ex.getStatus() == HttpStatus.SERVICE_UNAVAILABLE) {
                LOGGER.warn("User service unavailable; device {} removal will be re-synced later.", id);
            } else {
                throw ex;
            }
        }
        LOGGER.debug("Device with id {} was deleted from db", id);

        // Sync
        try {
            com.example.demo.dtos.SyncDeviceDTO syncDTO = new com.example.demo.dtos.SyncDeviceDTO("DELETE", id, null,
                    null);
            rabbitTemplate.convertAndSend(com.example.demo.config.RabbitMQConfig.SYNC_EXCHANGE, "", syncDTO);
        } catch (Exception e) {
            LOGGER.error("Failed to send sync message", e);
        }
    }

    @Transactional
    public UUID update(DeviceDetailsDTO deviceDTO) {
        UUID id = deviceDTO.getId();
        Device existingDevice = deviceRepository.findById(id)
                .orElseThrow(() -> {
                    LOGGER.error("Device with id {} was not found in db", id);
                    return new ResourceNotFoundException(Device.class.getSimpleName() + " with id: " + id);
                });

        existingDevice.setName(deviceDTO.getName());
        existingDevice.setDescription(deviceDTO.getDescription());
        existingDevice.setMaxConsumption(deviceDTO.getMaxConsumption());

        Device updatedDevice = deviceRepository.save(existingDevice);

        if (deviceDTO.getUserId() != null) {
            assignInternal(updatedDevice, deviceDTO.getUserId());
        } else {
            assignmentRepository.findByDeviceId(updatedDevice.getId()).ifPresent(assignment -> {
                UUID previousOwner = assignment.getUserId();
                assignmentRepository.delete(assignment);
                userClient.syncUnassignment(previousOwner, updatedDevice.getId(), getAuthorizationHeader());
            });
        }

        LOGGER.debug("Device with id {} was updated in db", updatedDevice.getId());

        // Sync
        try {
            UUID userId = deviceDTO.getUserId();
            if (userId == null) {
                // Check if it has an assignment
                userId = assignmentRepository.findByDeviceId(updatedDevice.getId()).map(DeviceAssignment::getUserId)
                        .orElse(null);
            }
            com.example.demo.dtos.SyncDeviceDTO syncDTO = new com.example.demo.dtos.SyncDeviceDTO("UPDATE",
                    updatedDevice.getId(), updatedDevice.getMaxConsumption(), userId);
            rabbitTemplate.convertAndSend(com.example.demo.config.RabbitMQConfig.SYNC_EXCHANGE, "", syncDTO);
        } catch (Exception e) {
            LOGGER.error("Failed to send sync message", e);
        }

        return updatedDevice.getId();
    }

    @Transactional
    public UUID partialUpdate(UUID id, DeviceDetailsDTO deviceDTO) {
        Device existingDevice = deviceRepository.findById(id)
                .orElseThrow(() -> {
                    LOGGER.error("Device with id {} was not found in db", id);
                    return new ResourceNotFoundException(Device.class.getSimpleName() + " with id: " + id);
                });

        if (deviceDTO.getName() != null && !deviceDTO.getName().isBlank()) {
            existingDevice.setName(deviceDTO.getName());
        }

        if (deviceDTO.getDescription() != null && !deviceDTO.getDescription().isBlank()) {
            existingDevice.setDescription(deviceDTO.getDescription());
        }

        if (deviceDTO.getMaxConsumption() != null) {
            existingDevice.setMaxConsumption(deviceDTO.getMaxConsumption());
        }

        Device updatedDevice = deviceRepository.save(existingDevice);

        if (deviceDTO.getUserId() != null) {
            assignInternal(updatedDevice, deviceDTO.getUserId());
        }

        LOGGER.debug("Device with id {} was partially updated in db", updatedDevice.getId());

        // Sync
        try {
            UUID userId = deviceDTO.getUserId();
            if (userId == null) {
                userId = assignmentRepository.findByDeviceId(updatedDevice.getId()).map(DeviceAssignment::getUserId)
                        .orElse(null);
            }
            com.example.demo.dtos.SyncDeviceDTO syncDTO = new com.example.demo.dtos.SyncDeviceDTO("UPDATE",
                    updatedDevice.getId(), updatedDevice.getMaxConsumption(), userId);
            rabbitTemplate.convertAndSend(com.example.demo.config.RabbitMQConfig.SYNC_EXCHANGE, "", syncDTO);
        } catch (Exception e) {
            LOGGER.error("Failed to send sync message", e);
        }

        return updatedDevice.getId();
    }

    @Transactional
    public DeviceDetailsDTO assignDevice(UUID deviceId, UUID userId) {
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(
                        () -> new ResourceNotFoundException(Device.class.getSimpleName() + " with id: " + deviceId));

        assignInternal(device, userId);

        // Sync
        try {
            com.example.demo.dtos.SyncDeviceDTO syncDTO = new com.example.demo.dtos.SyncDeviceDTO("UPDATE",
                    device.getId(), device.getMaxConsumption(), userId);
            rabbitTemplate.convertAndSend(com.example.demo.config.RabbitMQConfig.SYNC_EXCHANGE, "", syncDTO);
        } catch (Exception e) {
            LOGGER.error("Failed to send sync message", e);
        }

        return DeviceBuilder.toDeviceDetailsDTO(device, userId);
    }

    @Transactional
    public DeviceDetailsDTO unassignDevice(UUID deviceId) {
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(
                        () -> new ResourceNotFoundException(Device.class.getSimpleName() + " with id: " + deviceId));

        assignmentRepository.findByDeviceId(deviceId).ifPresent(assignment -> {
            UUID previousOwner = assignment.getUserId();
            assignmentRepository.delete(assignment);
            try {
                userClient.syncUnassignment(previousOwner, deviceId, getAuthorizationHeader());
            } catch (CustomException ex) {
                if (ex.getStatus() == HttpStatus.SERVICE_UNAVAILABLE) {
                    LOGGER.warn("User service unavailable; unassignment of device {} will be re-synced later.",
                            deviceId);
                } else {
                    throw ex;
                }
            }
        });

        // Sync
        try {
            com.example.demo.dtos.SyncDeviceDTO syncDTO = new com.example.demo.dtos.SyncDeviceDTO("UPDATE",
                    device.getId(), device.getMaxConsumption(), null);
            rabbitTemplate.convertAndSend(com.example.demo.config.RabbitMQConfig.SYNC_EXCHANGE, "", syncDTO);
        } catch (Exception e) {
            LOGGER.error("Failed to send sync message", e);
        }

        return DeviceBuilder.toDeviceDetailsDTO(device, null);
    }

    private void assignInternal(Device device, UUID userId) {
        String authHeader = getAuthorizationHeader();
        PersonSnapshot personSnapshot = personCacheService.ensurePersonAvailable(userId, authHeader);
        LOGGER.debug("Assigning device {} to cached user {}", device.getId(), personSnapshot.getId());

        DeviceAssignment assignment = assignmentRepository.findByDeviceId(device.getId())
                .orElseGet(() -> new DeviceAssignment(device, userId));

        assignment.setDevice(device);
        assignment.setUserId(userId);
        assignmentRepository.save(assignment);

        try {
            userClient.syncAssignment(userId, device.getId(), authHeader);
        } catch (CustomException ex) {
            if (ex.getStatus() == HttpStatus.SERVICE_UNAVAILABLE) {
                LOGGER.warn("User service unavailable; assignment of device {} to user {} will be re-synced later.",
                        device.getId(), userId);
            } else {
                throw ex;
            }
        }
    }

    private String getAuthorizationHeader() {
        HttpServletRequest currentRequest = requestProvider.getIfAvailable();
        return currentRequest == null ? null : currentRequest.getHeader("Authorization");
    }
}
