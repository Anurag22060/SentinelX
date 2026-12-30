package com.sentinelx.controller;

import com.sentinelx.dto.FraudDtos.*;
import com.sentinelx.service.FraudConfigService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/fraud")
@Tag(name = "Fraud detection configuration")
public class FraudController {
    private final FraudConfigService service;

    public FraudController(FraudConfigService service) {
        this.service = service;
    }

    @GetMapping("/rules")
    public List<RuleResponse> rules() {
        return service.rules();
    }

    @PutMapping("/rules/{code}")
    @PreAuthorize("hasRole('ADMIN')")
    public RuleResponse updateRule(@PathVariable String code, @Valid @RequestBody UpdateRuleRequest request) {
        return service.updateRule(code, request);
    }

    @GetMapping("/settings")
    public SettingsDto settings() {
        return service.settings();
    }

    @PutMapping("/settings")
    @PreAuthorize("hasRole('ADMIN')")
    public SettingsDto updateSettings(@Valid @RequestBody SettingsDto request) {
        return service.updateSettings(request);
    }

    @GetMapping("/devices")
    public List<DeviceResponse> devices() {
        return service.devices();
    }

    @PostMapping("/devices")
    @PreAuthorize("hasAnyRole('ADMIN','FRAUD_ANALYST')")
    @ResponseStatus(HttpStatus.CREATED)
    public DeviceResponse addDevice(@Valid @RequestBody DeviceRequest request) {
        return service.addDevice(request);
    }

    @DeleteMapping("/devices/{deviceId}")
    @PreAuthorize("hasAnyRole('ADMIN','FRAUD_ANALYST')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeDevice(@PathVariable String deviceId) {
        service.removeDevice(deviceId);
    }
}
