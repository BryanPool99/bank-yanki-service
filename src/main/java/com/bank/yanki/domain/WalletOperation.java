package com.bank.yanki.domain;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Tracks a wallet funds request processed asynchronously through the account service.
 *
 * <p>The {@code id} is the caller-supplied request identifier and doubles as the
 * idempotency key, so a repeated request never moves money twice.</p>
 *
 * @param id idempotency identifier shared with the account service
 * @param walletId wallet that requested the movement
 * @param accountId primary account linked to the wallet
 * @param operation {@code LOAD} or {@code WITHDRAW}
 * @param amount positive amount to move
 * @param status current lifecycle status
 * @param reason rejection reason or approval marker
 * @param createdAt request timestamp
 * @param updatedAt last lifecycle transition timestamp
 */
public record WalletOperation(
		String id,
		String walletId,
		String accountId,
		String operation,
		BigDecimal amount,
		WalletOperationStatus status,
		String reason,
		Instant createdAt,
		Instant updatedAt) {

	/**
	 * Validates identity, operation, amount, and status.
	 */
	public WalletOperation {
		if (id == null || id.isBlank()) {
			throw new IllegalArgumentException("Wallet operation identifier is required");
		}
		if (walletId == null || walletId.isBlank()) {
			throw new IllegalArgumentException("Wallet identifier is required");
		}
		if (accountId == null || accountId.isBlank()) {
			throw new IllegalArgumentException("A primary account is required for wallet operations");
		}
		if (!"LOAD".equals(operation) && !"WITHDRAW".equals(operation)) {
			throw new IllegalArgumentException("Wallet operation must be LOAD or WITHDRAW");
		}
		if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new IllegalArgumentException("Wallet operation amount must be positive");
		}
		if (status == null) {
			throw new IllegalArgumentException("Wallet operation status is required");
		}
	}

	/**
	 * Marks the request as approved by the account service.
	 *
	 * @param at transition timestamp
	 * @return updated operation
	 */
	public WalletOperation approve(Instant at) {
		return new WalletOperation(id, walletId, accountId, operation, amount,
				WalletOperationStatus.APPROVED, "APPROVED", createdAt, at);
	}

	/**
	 * Marks the request as rejected by the account service.
	 *
	 * @param detail rejection reason
	 * @param at transition timestamp
	 * @return updated operation
	 */
	public WalletOperation reject(String detail, Instant at) {
		String reason = detail == null || detail.isBlank() ? "REJECTED" : detail;
		return new WalletOperation(id, walletId, accountId, operation, amount,
				WalletOperationStatus.REJECTED, reason, createdAt, at);
	}

	/**
	 * Indicates whether the request is still awaiting a result.
	 *
	 * @return {@code true} when the operation is pending
	 */
	public boolean isPending() {
		return status == WalletOperationStatus.PENDING;
	}
}
