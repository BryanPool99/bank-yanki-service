package com.bank.yanki.domain;

import java.math.BigDecimal;
import java.time.Instant;

public record WalletTransfer(
		String id,
		String sourcePhone,
		String targetPhone,
		BigDecimal amount,
		Instant occurredAt) {
}
