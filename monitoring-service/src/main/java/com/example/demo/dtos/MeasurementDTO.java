package com.example.demo.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.io.Serializable;

public class MeasurementDTO implements Serializable {

    @JsonProperty("device_id")
    private String deviceId;

    @JsonProperty("timestamp")
    private String timestamp; // ISO format string

    @JsonProperty("consumption")
    private Double consumption;

    public MeasurementDTO() {
    }

    public MeasurementDTO(String deviceId, String timestamp, Double consumption) {
        this.deviceId = deviceId;
        this.timestamp = timestamp;
        this.consumption = consumption;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public Double getConsumption() {
        return consumption;
    }

    public void setConsumption(Double consumption) {
        this.consumption = consumption;
    }

    @Override
    public String toString() {
        return "MeasurementDTO{" +
                "deviceId='" + deviceId + '\'' +
                ", timestamp='" + timestamp + '\'' +
                ", consumption=" + consumption +
                '}';
    }
}
