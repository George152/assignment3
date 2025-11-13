package com.example.demo.services;

import com.example.demo.clients.UserClient;
import com.example.demo.dtos.DeviceDTO;
import com.example.demo.dtos.DeviceDetailsDTO;
import com.example.demo.dtos.builders.DeviceBuilder;
import com.example.demo.entities.Device;
import com.example.demo.entities.DeviceAssignment;
import com.example.demo.handlers.exceptions.model.ResourceNotFoundException;
import com.example.demo.repositories.DeviceAssignmentRepository;
import com.example.demo.repositories.DeviceRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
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
    private final ObjectProvider<HttpServletRequest> requestProvider;

    public DeviceService(DeviceRepository deviceRepository,
            DeviceAssignmentRepository assignmentRepository,
            UserClient userClient,
            ObjectProvider<HttpServletRequest> requestProvider) {
        this.deviceRepository = deviceRepository;
        this.assignmentRepository = assignmentRepository;
        this.userClient = userClient;
        this.requestProvider = requestProvider;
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
        userClient.syncRemoveDevice(id, getAuthorizationHeader());
        LOGGER.debug("Device with id {} was deleted from db", id);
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
        return updatedDevice.getId();
    }

    @Transactional
    public DeviceDetailsDTO assignDevice(UUID deviceId, UUID userId) {
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(
                        () -> new ResourceNotFoundException(Device.class.getSimpleName() + " with id: " + deviceId));

        assignInternal(device, userId);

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
            userClient.syncUnassignment(previousOwner, deviceId, getAuthorizationHeader());
        });

        return DeviceBuilder.toDeviceDetailsDTO(device, null);
    }

    private void assignInternal(Device device, UUID userId) {
        String authHeader = getAuthorizationHeader();
        userClient.validateUser(userId, authHeader);

        DeviceAssignment assignment = assignmentRepository.findByDeviceId(device.getId())
                .orElseGet(() -> new DeviceAssignment(device, userId));

        assignment.setDevice(device);
        assignment.setUserId(userId);
        assignmentRepository.save(assignment);

        userClient.syncAssignment(userId, device.getId(), authHeader);
    }

    private String getAuthorizationHeader() {
        HttpServletRequest currentRequest = requestProvider.getIfAvailable();
        return currentRequest == null ? null : currentRequest.getHeader("Authorization");
    }
}
