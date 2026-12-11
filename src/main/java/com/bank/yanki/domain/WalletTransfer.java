package com.bank.yanki.domain;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Records a wallet-to-wallet transfer.
 *
 * <p>The {@code id} is the caller-supplied request identifier and doubles as the
 * idempotency key for the movement.</p>
 *
 * @param id idempotency identifier for the transfer
 * @param sourcePhone paying wallet phone
 * @param targetPhone receiving wallet phone
 * @param amount transferred amount
 * @param occurredAt transfer timestamp
 */
public record WalletTransfer(
		String id,
		String sourcePhone,
		String targetPhone,
		BigDecimal amount,
		Instant occurredAt) {

	/**
	 * Validates identity, phones, amount, and timestamp.
	 */
	public WalletTransfer {
		if (id == null || id.isBlank()) {
			throw new IllegalArgumentException("Transfer identifier is required");
		}
		if (sourcePhone == null || sourcePhone.isBlank()
				|| targetPhone == null || targetPhone.isBlank()) {
			throw new IllegalArgumentException("Both wallet phones are required");
		}
		if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new IllegalArgumentException("Transfer amount must be positive");
		}
		if (occurredAt == null) {
			throw new IllegalArgumentException("Transfer timestamp is required");
		}
	}
}
