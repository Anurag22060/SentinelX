package com.sentinelx.service;

import com.sentinelx.dto.FraudDtos.*;
import com.sentinelx.entity.FraudRule;
import com.sentinelx.entity.FraudSettings;
import com.sentinelx.entity.SuspiciousDevice;
import com.sentinelx.exception.ApiException;
import com.sentinelx.mapper.Mapper;
import com.sentinelx.repository.*;
import com.sentinelx.security.CurrentUser;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FraudConfigService {
    private final FraudRuleRepository rules;
    private final FraudSettingsRepository settings;
    private final SuspiciousDeviceRepository devices;
    private final AuditService audit;

    public FraudConfigService(FraudRuleRepository rules, FraudSettingsRepository settings,
            SuspiciousDeviceRepository devices, AuditService audit) {
        this.rules = rules;
        this.settings = settings;
        this.devices = devices;
        this.audit = audit;
    }

    public List<RuleResponse> rules() {
        return rules.findAll(Sort.by("code")).stream().map(Mapper::rule).toList();
    }

    @Transactional
    public RuleResponse updateRule(String code, UpdateRuleRequest r) {
        FraudRule rule = rules.findById(code).orElseThrow(() -> ApiException.notFound("Fraud rule", code));
        // A rule that was seeded with a threshold or window needs one to stay evaluable.
        if (rule.getThreshold() != null && r.threshold() == null
                || rule.getWindowSeconds() != null && r.windowSeconds() == null) {
            throw ApiException.rule("MISSING_RULE_PARAMETER", "This rule requires its threshold/window parameters");
        }
        rule.setEnabled(r.enabled());
        rule.setWeight(r.weight());
        if (rule.getThreshold() != null) rule.setThreshold(r.threshold());
        if (rule.getWindowSeconds() != null) rule.setWindowSeconds(r.windowSeconds());
        audit.record("RULE_UPDATED", "FRAUD_RULE", code, "enabled=" + r.enabled() + " weight=" + r.weight()
                + " threshold=" + rule.getThreshold() + " window=" + rule.getWindowSeconds());
        return Mapper.rule(rule);
    }

    public SettingsDto settings() {
        FraudSettings s = settings.findById(1).orElseThrow();
        return new SettingsDto(s.getFlagThreshold(), s.getBlockThreshold());
    }

    @Transactional
    public SettingsDto updateSettings(SettingsDto dto) {
        if (dto.flagThreshold() >= dto.blockThreshold()) {
            throw ApiException.rule("INVALID_THRESHOLDS", "Flag threshold must be below the block threshold");
        }
        FraudSettings s = settings.findById(1).orElseThrow();
        s.setFlagThreshold(dto.flagThreshold());
        s.setBlockThreshold(dto.blockThreshold());
        audit.record("THRESHOLDS_UPDATED", "FRAUD_SETTINGS", "1",
                "flag=" + dto.flagThreshold() + " block=" + dto.blockThreshold());
        return dto;
    }

    public List<DeviceResponse> devices() {
        return devices.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream().map(Mapper::device).toList();
    }

    @Transactional
    public DeviceResponse addDevice(DeviceRequest r) {
        if (devices.existsById(r.deviceId())) {
            throw ApiException.conflict("DEVICE_EXISTS", "Device is already listed");
        }
        SuspiciousDevice d = new SuspiciousDevice();
        d.setDeviceId(r.deviceId().trim());
        d.setReason(r.reason());
        d.setAddedBy(CurrentUser.username());
        d.setCreatedAt(Instant.now());
        devices.save(d);
        audit.record("DEVICE_BLACKLISTED", "DEVICE", d.getDeviceId(), r.reason());
        return Mapper.device(d);
    }

    @Transactional
    public void removeDevice(String deviceId) {
        if (!devices.existsById(deviceId)) throw ApiException.notFound("Device", deviceId);
        devices.deleteById(deviceId);
        audit.record("DEVICE_REMOVED", "DEVICE", deviceId, null);
    }
}
