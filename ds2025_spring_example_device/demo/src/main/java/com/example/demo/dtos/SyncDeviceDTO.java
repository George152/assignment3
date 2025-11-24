package com.example.demo.dtos;

import java.io.Serializable;
import java.util.UUID;

public class SyncDeviceDTO implements Serializable {
    private String action; // CREATE, DELETE, UPDATE
    private UUID id;
    private Double maxHourlyConsumption;
    private UUID userId;

    public SyncDeviceDTO() {
    }

    public SyncDeviceDTO(String action, UUID id, Double maxHourlyConsumption, UUID userId) {
        this.action = action;
        this.id = id;
        this.maxHourlyConsumption = maxHourlyConsumption;
        this.userId = userId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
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

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }
}
