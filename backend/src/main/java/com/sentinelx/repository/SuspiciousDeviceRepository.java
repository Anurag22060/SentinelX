package com.sentinelx.repository;

import com.sentinelx.entity.SuspiciousDevice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SuspiciousDeviceRepository extends JpaRepository<SuspiciousDevice, String> {
}
