package com.example.demo.services;

import com.example.demo.config.RabbitMQConfig;
import com.example.demo.dtos.MeasurementDTO;
import com.example.demo.dtos.SyncDeviceDTO;
import com.example.demo.dtos.SyncUserDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ConsumerService {

    @Autowired
    private MonitoringService monitoringService;

    @Autowired
    private ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitMQConfig.MONITORING_SYNC_QUEUE)
    public void consumeSyncMessage(Object message) {
        // We need to determine if it's User or Device sync.
        // Maybe the message has a "type" field or we try to parse.
        // Or we use different routing keys? But it's a Fanout exchange.
        // Let's assume the message structure allows us to differentiate.
        // Or we can try to map to one and if it fails try the other.
        // A better way is to wrap the message in a generic SyncDTO with a type field.
        // But for now, let's look at the payload.

        try {
            String json = objectMapper.writeValueAsString(message);
            // Simple heuristic or check fields
            if (json.contains("maxHourlyConsumption")) {
                SyncDeviceDTO dto = objectMapper.convertValue(message, SyncDeviceDTO.class);
                monitoringService.handleDeviceSync(dto);
            } else {
                SyncUserDTO dto = objectMapper.convertValue(message, SyncUserDTO.class);
                monitoringService.handleUserSync(dto);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @RabbitListener(queues = RabbitMQConfig.DEVICE_DATA_QUEUE)
    public void consumeDeviceData(MeasurementDTO dto) {
        System.out.println("Received measurement: " + dto);
        monitoringService.processMeasurement(dto);
    }
}
