package com.bank.yanki.application.exception;

/**
 * Signals that a wallet operation violates a business rule.
 */
public class WalletRuleViolationException extends RuntimeException {

	/**
	 * Creates the exception with a human-readable reason.
	 *
	 * @param message rule violation description
	 */
	public WalletRuleViolationException(String message) {
		super(message);
	}
}
