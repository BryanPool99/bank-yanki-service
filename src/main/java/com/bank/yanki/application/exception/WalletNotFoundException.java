package com.bank.yanki.application.exception;

/**
 * Signals that a requested wallet does not exist.
 */
public class WalletNotFoundException extends RuntimeException {

	/**
	 * Creates the exception for a wallet lookup.
	 *
	 * @param message human-readable description
	 */
	public WalletNotFoundException(String message) {
		super(message);
	}
}
