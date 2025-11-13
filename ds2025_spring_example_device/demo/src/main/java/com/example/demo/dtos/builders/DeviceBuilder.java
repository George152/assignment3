package com.example.demo.dtos.builders;

import com.example.demo.dtos.DeviceDTO;
import com.example.demo.dtos.DeviceDetailsDTO;
import com.example.demo.entities.Device;

import java.util.UUID;

public class DeviceBuilder {

    private DeviceBuilder() {
    }

    public static DeviceDTO toDeviceDTO(Device device) {
        return toDeviceDTO(device, null);
    }

    public static DeviceDTO toDeviceDTO(Device device, UUID userId) {
        return new DeviceDTO(device.getId(), device.getName(), device.getMaxConsumption(), userId);
    }

    public static DeviceDetailsDTO toDeviceDetailsDTO(Device device) {
        return toDeviceDetailsDTO(device, null);
    }

    public static DeviceDetailsDTO toDeviceDetailsDTO(Device device, UUID userId) {
        return new DeviceDetailsDTO(
                device.getId(),
                device.getName(),
                device.getDescription(),
                device.getMaxConsumption(),
                userId);
    }

    public static Device toEntity(DeviceDetailsDTO deviceDTO) {
        return new Device(
                deviceDTO.getName(),
                deviceDTO.getDescription(),
                deviceDTO.getMaxConsumption());
    }
}
