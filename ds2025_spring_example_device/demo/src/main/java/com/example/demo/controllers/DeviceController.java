package com.example.demo.controllers;

import com.example.demo.dtos.DeviceDTO;
import com.example.demo.dtos.DeviceDetailsDTO;
import com.example.demo.services.DeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/devices")
@Validated
@Tag(name = "Devices", description = "Operations on devices")
@SecurityRequirement(name = "bearerAuth")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @GetMapping
    @Operation(summary = "List devices", description = "Returns all devices")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Devices returned", content = @Content(mediaType = "application/json", schema = @Schema(implementation = DeviceDTO.class)))
    })
    public ResponseEntity<List<DeviceDTO>> getDevices() {
        return ResponseEntity.ok(deviceService.findDevices());
    }

    @PostMapping
    @Operation(summary = "Create device", description = "Creates a new device")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Device created (Location header contains resource URL)"),
            @ApiResponse(responseCode = "400", description = "Validation failed")
    })
    public ResponseEntity<Void> createDevice(
            @Valid @RequestBody(description = "Device payload", required = true, content = @Content(schema = @Schema(implementation = DeviceDetailsDTO.class))) DeviceDetailsDTO device) {
        UUID id = deviceService.insert(device);
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
        return ResponseEntity.created(location).build();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get device", description = "Returns a device by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Device found", content = @Content(schema = @Schema(implementation = DeviceDetailsDTO.class))),
            @ApiResponse(responseCode = "404", description = "Device not found")
    })
    public ResponseEntity<DeviceDetailsDTO> getDevice(
            @Parameter(description = "Device id", required = true) @PathVariable UUID id) {
        return ResponseEntity.ok(deviceService.findDeviceById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update device", description = "Replaces a device")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Updated successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Device not found")
    })
    public ResponseEntity<Void> updateDevice(
            @Parameter(description = "Device id", required = true) @PathVariable UUID id,
            @Valid @RequestBody(description = "Device payload", required = true, content = @Content(schema = @Schema(implementation = DeviceDetailsDTO.class))) DeviceDetailsDTO device) {
        device.setId(id);
        deviceService.update(device);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete device", description = "Deletes a device by id")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Device not found")
    })
    public ResponseEntity<Void> deleteDevice(
            @Parameter(description = "Device id", required = true) @PathVariable UUID id) {
        deviceService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Partial update", description = "Partially updates a device")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Updated device returned", content = @Content(schema = @Schema(implementation = DeviceDetailsDTO.class))),
            @ApiResponse(responseCode = "404", description = "Device not found")
    })
    public ResponseEntity<DeviceDetailsDTO> partialUpdateDevice(
            @Parameter(description = "Device id", required = true) @PathVariable UUID id,
            @RequestBody(description = "Fields to update", required = true, content = @Content(schema = @Schema(implementation = DeviceDetailsDTO.class))) DeviceDetailsDTO device) {

        UUID updatedId = deviceService.partialUpdate(id, device);
        DeviceDetailsDTO updatedDevice = deviceService.findDeviceById(updatedId);
        return ResponseEntity.ok(updatedDevice);
    }
}
