package com.bank.yanki.application.port.out;

import com.bank.yanki.domain.WalletOperation;
import com.bank.yanki.domain.WalletTransfer;

/**
 * Publishes wallet domain events to Kafka.
 */
public interface WalletEventPublisherPort {

	/**
	 * Publishes a completed wallet-to-wallet transfer.
	 *
	 * @param transfer completed transfer
	 */
	void publishTransfer(WalletTransfer transfer);

	/**
	 * Requests the account service to move funds for a pending operation.
	 *
	 * @param operation pending wallet operation
	 */
	void publishFundsRequest(WalletOperation operation);
}
