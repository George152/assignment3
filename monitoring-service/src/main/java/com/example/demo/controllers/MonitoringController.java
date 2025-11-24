package com.example.demo.controllers;

import com.example.demo.entities.HourlyConsumption;
import com.example.demo.services.MonitoringService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/monitoring")
@CrossOrigin(origins = "*")
public class MonitoringController {

    @Autowired
    private MonitoringService monitoringService;

    @GetMapping("/history")
    public ResponseEntity<List<HourlyConsumption>> getHistory(
            @RequestParam UUID deviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        return ResponseEntity.ok(monitoringService.getHourlyConsumption(deviceId, date.atStartOfDay()));
    }
}
