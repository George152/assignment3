package com.example.demo.entities;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "monitored_devices")
public class MonitoredDevice {

    @Id
    private UUID id;

    private Double maxHourlyConsumption;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private MonitoredUser user;

    public MonitoredDevice() {
    }

    public MonitoredDevice(UUID id, Double maxHourlyConsumption, MonitoredUser user) {
        this.id = id;
        this.maxHourlyConsumption = maxHourlyConsumption;
        this.user = user;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Double getMaxHourlyConsumption() {
        return maxHourlyConsumption;
    }

    public void setMaxHourlyConsumption(Double maxHourlyConsumption) {
        this.maxHourlyConsumption = maxHourlyConsumption;
    }

    public MonitoredUser getUser() {
        return user;
    }

    public void setUser(MonitoredUser user) {
        this.user = user;
    }
}
