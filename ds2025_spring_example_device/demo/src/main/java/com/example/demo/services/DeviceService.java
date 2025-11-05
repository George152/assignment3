package com.example.demo.services;

import com.example.demo.dtos.DeviceDTO;
import com.example.demo.dtos.DeviceDetailsDTO;
import com.example.demo.dtos.builders.DeviceBuilder;
import com.example.demo.entities.Device;
import com.example.demo.handlers.exceptions.model.ResourceNotFoundException;
import com.example.demo.repositories.DeviceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class DeviceService {

    private static final Logger LOGGER = LoggerFactory.getLogger(DeviceService.class);
    private final DeviceRepository deviceRepository;

    public DeviceService(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    public List<DeviceDTO> findDevices() {
        List<Device> deviceList = deviceRepository.findAll();
        return deviceList.stream()
                .map(DeviceBuilder::toDeviceDTO)
                .collect(Collectors.toList());
    }

    public DeviceDetailsDTO findDeviceById(UUID id) {
        Optional<Device> deviceOptional = deviceRepository.findById(id);
        if (!deviceOptional.isPresent()) {
            LOGGER.error("Device with id {} was not found in db", id);
            throw new ResourceNotFoundException(Device.class.getSimpleName() + " with id: " + id);
        }
        return DeviceBuilder.toDeviceDetailsDTO(deviceOptional.get());
    }

    public UUID insert(DeviceDetailsDTO deviceDTO) {
        Device device = DeviceBuilder.toEntity(deviceDTO);
        device = deviceRepository.save(device);
        LOGGER.debug("Device with id {} was inserted in db", device.getId());
        return device.getId();
    }

    public void delete(UUID id) {
        Optional<Device> optionalDevice = deviceRepository.findById(id);
        if (!optionalDevice.isPresent()) {
            LOGGER.error("Device with id {} was not found in db", id);
            throw new ResourceNotFoundException(Device.class.getSimpleName() + " with id: " + id);
        }
        deviceRepository.delete(optionalDevice.get());
        LOGGER.debug("Device with id {} was deleted from db", id);
    }

    public UUID update(DeviceDetailsDTO deviceDTO) {
        UUID id = deviceDTO.getId();
        Optional<Device> optionalDevice = deviceRepository.findById(id);

        if (!optionalDevice.isPresent()) {
            LOGGER.error("Device with id {} was not found in db", id);
            throw new ResourceNotFoundException(Device.class.getSimpleName() + " with id: " + id);
        }

        Device existingDevice = optionalDevice.get();
        existingDevice.setName(deviceDTO.getName());
        existingDevice.setDescription(deviceDTO.getDescription());
        existingDevice.setMaxConsumption(deviceDTO.getMaxConsumption());
        existingDevice.setUserId(deviceDTO.getUserId());

        Device updatedDevice = deviceRepository.save(existingDevice);
        LOGGER.debug("Device with id {} was updated in db", updatedDevice.getId());
        return updatedDevice.getId();
    }

    public UUID partialUpdate(UUID id, DeviceDetailsDTO deviceDTO) {
        Optional<Device> optionalDevice = deviceRepository.findById(id);

        if (!optionalDevice.isPresent()) {
            LOGGER.error("Device with id {} was not found in db", id);
            throw new ResourceNotFoundException(Device.class.getSimpleName() + " with id: " + id);
        }

        Device existingDevice = optionalDevice.get();

        if (deviceDTO.getName() != null && !deviceDTO.getName().isBlank())
            existingDevice.setName(deviceDTO.getName());

        if (deviceDTO.getDescription() != null && !deviceDTO.getDescription().isBlank())
            existingDevice.setDescription(deviceDTO.getDescription());

        if (deviceDTO.getMaxConsumption() != null)
            existingDevice.setMaxConsumption(deviceDTO.getMaxConsumption());

        if (deviceDTO.getUserId() != null)
            existingDevice.setUserId(deviceDTO.getUserId());

        Device updatedDevice = deviceRepository.save(existingDevice);
        LOGGER.debug("Device with id {} was partially updated in db", updatedDevice.getId());
        return updatedDevice.getId();
    }
}
