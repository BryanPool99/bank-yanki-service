package com.bank.yanki.domain;

/**
 * Lifecycle of a wallet funds request that is processed through Kafka.
 */
public enum WalletOperationStatus {

	/**
	 * The request was published and is awaiting the account-service result.
	 */
	PENDING,

	/**
	 * The linked account was updated and the wallet balance was adjusted.
	 */
	APPROVED,

	/**
	 * The linked account rejected the movement.
	 */
	REJECTED
}
