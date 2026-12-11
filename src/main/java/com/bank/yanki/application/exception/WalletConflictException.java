package com.bank.yanki.application.exception;

/**
 * Signals that a wallet registration conflicts with an existing record.
 */
public class WalletConflictException extends RuntimeException {

	/**
	 * Creates the exception with a human-readable reason.
	 *
	 * @param message conflict description
	 */
	public WalletConflictException(String message) {
		super(message);
	}
}
