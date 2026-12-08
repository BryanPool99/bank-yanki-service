package com.bank.yanki.infrastructure.kafka;

import java.math.BigDecimal;
import java.time.Instant;

public record YankiTransferEvent(
		String transferId,
		String sourcePhone,
		String targetPhone,
		BigDecimal amount,
		Instant occurredAt) {
}
