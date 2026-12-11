package com.bank.yanki.infrastructure.rest;

import com.bank.yanki.application.exception.WalletConflictException;
import com.bank.yanki.application.exception.WalletNotFoundException;
import com.bank.yanki.application.exception.WalletRuleViolationException;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;

/**
 * Converts wallet application errors into stable HTTP responses.
 */
@RestControllerAdvice
public class WalletExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(WalletExceptionHandler.class);

	/**
	 * Maps a missing wallet or operation to 404.
	 *
	 * @param exception not-found error
	 * @return error body
	 */
	@ExceptionHandler(WalletNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleNotFound(WalletNotFoundException exception) {
		log.warn("Wallet request rejected: {}", exception.getMessage());
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
				.body(ErrorResponse.of(HttpStatus.NOT_FOUND, exception.getMessage()));
	}

	/**
	 * Maps business-rule violations to 422.
	 *
	 * @param exception rule violation
	 * @return error body
	 */
	@ExceptionHandler(WalletRuleViolationException.class)
	public ResponseEntity<ErrorResponse> handleRuleViolation(WalletRuleViolationException exception) {
		log.warn("Wallet request rejected: {}", exception.getMessage());
		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
				.body(ErrorResponse.of(HttpStatus.UNPROCESSABLE_ENTITY, exception.getMessage()));
	}

	/**
	 * Maps duplicate registrations to 409.
	 *
	 * @param exception conflict error
	 * @return error body
	 */
	@ExceptionHandler(WalletConflictException.class)
	public ResponseEntity<ErrorResponse> handleConflict(WalletConflictException exception) {
		log.warn("Wallet request rejected: {}", exception.getMessage());
		return ResponseEntity.status(HttpStatus.CONFLICT)
				.body(ErrorResponse.of(HttpStatus.CONFLICT, exception.getMessage()));
	}

	/**
	 * Maps request validation failures to 400.
	 *
	 * @param exception validation error
	 * @return error body
	 */
	@ExceptionHandler(WebExchangeBindException.class)
	public ResponseEntity<ErrorResponse> handleValidation(WebExchangeBindException exception) {
		String message = exception.getFieldErrors().stream()
				.findFirst()
				.map(error -> error.getField() + ": " + error.getDefaultMessage())
				.orElse("Invalid request");
		return ResponseEntity.badRequest().body(ErrorResponse.of(HttpStatus.BAD_REQUEST, message));
	}

	/**
	 * Maps malformed arguments to 400.
	 *
	 * @param exception argument error
	 * @return error body
	 */
	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<ErrorResponse> handleBadRequest(IllegalArgumentException exception) {
		return ResponseEntity.badRequest().body(ErrorResponse.of(HttpStatus.BAD_REQUEST, exception.getMessage()));
	}

	/**
	 * Maps unexpected errors to 500.
	 *
	 * @param exception unexpected error
	 * @return error body
	 */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleUnexpected(Exception exception) {
		log.error("Unexpected wallet error", exception);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(ErrorResponse.of(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error"));
	}

	/**
	 * Stable error payload.
	 *
	 * @param timestamp error timestamp
	 * @param status HTTP status code
	 * @param error HTTP status reason
	 * @param message human-readable description
	 */
	public record ErrorResponse(Instant timestamp, int status, String error, String message) {

		/**
		 * Builds an error payload for a status and message.
		 *
		 * @param status HTTP status
		 * @param message description
		 * @return error payload
		 */
		static ErrorResponse of(HttpStatus status, String message) {
			return new ErrorResponse(Instant.now(), status.value(), status.getReasonPhrase(), message);
		}
	}
}
