package com.example.demo.services;

import com.example.demo.dtos.MeasurementDTO;
import com.example.demo.dtos.SyncDeviceDTO;
import com.example.demo.dtos.SyncUserDTO;
import com.example.demo.entities.HourlyConsumption;
import com.example.demo.entities.Measurement;
import com.example.demo.entities.MonitoredDevice;
import com.example.demo.entities.MonitoredUser;
import com.example.demo.repositories.HourlyConsumptionRepository;
import com.example.demo.repositories.MeasurementRepository;
import com.example.demo.repositories.MonitoredDeviceRepository;
import com.example.demo.repositories.MonitoredUserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.List;

@Service
public class MonitoringService {

    @Autowired
    private MonitoredUserRepository userRepository;

    @Autowired
    private MonitoredDeviceRepository deviceRepository;

    @Autowired
    private MeasurementRepository measurementRepository;

    @Autowired
    private HourlyConsumptionRepository hourlyConsumptionRepository;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Transactional
    public void handleUserSync(SyncUserDTO dto) {
        if ("CREATE".equalsIgnoreCase(dto.getAction()) || "UPDATE".equalsIgnoreCase(dto.getAction())) {
            MonitoredUser user = new MonitoredUser(dto.getId(), dto.getUsername());
            userRepository.save(user);
        } else if ("DELETE".equalsIgnoreCase(dto.getAction())) {
            userRepository.deleteById(dto.getId());
        }
    }

    @Transactional
    public void handleDeviceSync(SyncDeviceDTO dto) {
        if ("CREATE".equalsIgnoreCase(dto.getAction()) || "UPDATE".equalsIgnoreCase(dto.getAction())) {
            MonitoredUser user = null;
            if (dto.getUserId() != null) {
                user = userRepository.findById(dto.getUserId()).orElse(null);
            }
            MonitoredDevice device = new MonitoredDevice(dto.getId(), dto.getMaxHourlyConsumption(), user);
            deviceRepository.save(device);
        } else if ("DELETE".equalsIgnoreCase(dto.getAction())) {
            deviceRepository.deleteById(dto.getId());
        }
    }

    @Transactional
    public void processMeasurement(MeasurementDTO dto) {
        UUID deviceId = UUID.fromString(dto.getDeviceId());
        MonitoredDevice device = deviceRepository.findById(deviceId).orElse(null);
        if (device == null) {
            System.out.println("Device not found: " + deviceId);
            return;
        }

        LocalDateTime timestamp = LocalDateTime.parse(dto.getTimestamp(), DateTimeFormatter.ISO_DATE_TIME);
        Measurement measurement = new Measurement(timestamp, dto.getConsumption(), device);
        measurementRepository.save(measurement);

        // Aggregate Hourly
        // Simple logic: Find existing hourly record for this hour, add value.
        // Or if it's a cumulative reading, take the difference?
        // Requirement: "compute the hourly energy consumption".
        // Simulator: "Each simulated smart meter reading represents the energy consumed
        // over a 10-minute interval."
        // So we just sum them up for the hour.

        LocalDateTime hourStart = timestamp.withMinute(0).withSecond(0).withNano(0);
        // Check if we have an entry for this hour
        // Ideally we should have a unique constraint on device + hour
        // For simplicity, let's just find by device and exact timestamp (hour start)
        // But JPA find might return list. Let's assume we handle it.

        // Better: Fetch all measurements for this hour and sum them up?
        // Or keep a running total in HourlyConsumption?
        // Let's keep a running total.

        List<HourlyConsumption> existing = hourlyConsumptionRepository.findByDeviceIdAndTimestampBetween(
                deviceId, hourStart, hourStart.plusHours(1));

        HourlyConsumption hourly;
        if (existing.isEmpty()) {
            hourly = new HourlyConsumption(hourStart, dto.getConsumption(), device);
        } else {
            // Should be only one if we manage it correctly
            hourly = existing.get(0);
            hourly.setTotalConsumption(hourly.getTotalConsumption() + dto.getConsumption());
        }
        hourlyConsumptionRepository.save(hourly);

        // Check for max consumption
        if (hourly.getTotalConsumption() > device.getMaxHourlyConsumption()) {
            // Send alert via WebSocket
            messagingTemplate.convertAndSend("/topic/alerts/" + device.getUser().getId(),
                    "Alert: Device " + device.getId() + " exceeded max consumption! Current: "
                            + hourly.getTotalConsumption());
        }

        // Send update to frontend for real-time chart
        messagingTemplate.convertAndSend("/topic/measurements/" + device.getId(), dto);
    }

    public List<HourlyConsumption> getHourlyConsumption(UUID deviceId, LocalDateTime date) {
        LocalDateTime start = date.withHour(0).withMinute(0).withSecond(0);
        LocalDateTime end = date.withHour(23).withMinute(59).withSecond(59);
        return hourlyConsumptionRepository.findByDeviceIdAndTimestampBetween(deviceId, start, end);
    }
}
