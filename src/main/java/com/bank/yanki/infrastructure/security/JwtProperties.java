package com.bank.yanki.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "bank.security.jwt")
public record JwtProperties(String issuer, String secret) {
}
