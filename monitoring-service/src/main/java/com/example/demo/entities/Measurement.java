package com.example.demo.entities;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "measurements")
public class Measurement {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    private LocalDateTime timestamp;
    private Double value;

    @ManyToOne
    @JoinColumn(name = "device_id")
    private MonitoredDevice device;

    public Measurement() {
    }

    public Measurement(LocalDateTime timestamp, Double value, MonitoredDevice device) {
        this.timestamp = timestamp;
        this.value = value;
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

    public Double getValue() {
        return value;
    }

    public void setValue(Double value) {
        this.value = value;
    }

    public MonitoredDevice getDevice() {
        return device;
    }

    public void setDevice(MonitoredDevice device) {
        this.device = device;
    }
}
