package com.example.demo.entities;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "hourly_consumption")
public class HourlyConsumption {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    private LocalDateTime timestamp; // The start of the hour
    private Double totalConsumption;

    @ManyToOne
    @JoinColumn(name = "device_id")
    private MonitoredDevice device;

    public HourlyConsumption() {
    }

    public HourlyConsumption(LocalDateTime timestamp, Double totalConsumption, MonitoredDevice device) {
        this.timestamp = timestamp;
        this.totalConsumption = totalConsumption;
        this.device = device;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public Double getTotalConsumption() {
        return totalConsumption;
    }

    public void setTotalConsumption(Double totalConsumption) {
        this.totalConsumption = totalConsumption;
    }

    public MonitoredDevice getDevice() {
        return device;
    }

    public void setDevice(MonitoredDevice device) {
        this.device = device;
    }
}
