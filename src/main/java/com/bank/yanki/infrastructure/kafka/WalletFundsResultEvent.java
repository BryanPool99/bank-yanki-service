package com.bank.yanki.infrastructure.kafka;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Wallet funds result emitted by the account service.
 *
 * @param requestId request identifier
 * @param walletId wallet identifier
 * @param accountId account identifier
 * @param operation requested operation
 * @param approved whether the account balance changed
 * @param balance account balance after processing
 * @param reason outcome reason
 * @param occurredAt processing timestamp
 */
public record WalletFundsResultEvent(
		String requestId,
		String walletId,
		String accountId,
		String operation,
		boolean approved,
		BigDecimal balance,
		String reason,
		Instant occurredAt) {
}
