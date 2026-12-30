package com.sentinelx.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("sentinelx.jwt")
public record JwtProperties(String secret, long ttlMinutes) {
}
