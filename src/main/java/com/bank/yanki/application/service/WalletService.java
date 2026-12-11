package com.bank.yanki.application.service;

import com.bank.yanki.application.exception.WalletConflictException;
import com.bank.yanki.application.exception.WalletNotFoundException;
import com.bank.yanki.application.exception.WalletRuleViolationException;
import com.bank.yanki.application.port.in.WalletUseCase;
import com.bank.yanki.application.port.out.WalletEventPublisherPort;
import com.bank.yanki.application.port.out.WalletPersistencePort;
import com.bank.yanki.domain.DocumentType;
import com.bank.yanki.domain.Wallet;
import com.bank.yanki.domain.WalletOperation;
import com.bank.yanki.domain.WalletOperationStatus;
import com.bank.yanki.domain.WalletStatus;
import com.bank.yanki.domain.WalletTransfer;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Implements wallet registration, internal transfers, and account-backed funds movements.
 */
@Service
@RequiredArgsConstructor
public class WalletService implements WalletUseCase {

	private static final String LOAD = "LOAD";

	private static final String WITHDRAW = "WITHDRAW";

	private final WalletPersistencePort persistencePort;

	private final WalletEventPublisherPort eventPublisherPort;

	/**
	 * Registers a new wallet.
	 *
	 * @param documentType holder document type
	 * @param documentNumber holder document number
	 * @param phone unique wallet phone
	 * @param imei device identifier
	 * @param email holder email
	 * @param debitCardId optional linked debit card
	 * @return created wallet
	 */
	@Override
	public Single<Wallet> register(
			DocumentType documentType,
			String documentNumber,
			String phone,
			String imei,
			String email,
			String debitCardId) {
		if (documentType == null || isBlank(documentNumber) || isBlank(phone)
				|| isBlank(imei) || isBlank(email)) {
			return Single.error(new IllegalArgumentException("Wallet registration fields are required"));
		}
		return persistencePort.findByPhone(phone)
				.isEmpty()
				.flatMap(empty -> Boolean.TRUE.equals(empty)
						? persistencePort.save(new Wallet(null, documentType, documentNumber, phone,
								imei, email, BigDecimal.ZERO, debitCardId, null, WalletStatus.ACTIVE))
						: Single.error(new WalletConflictException("Phone is already registered")));
	}

	/**
	 * Finds a wallet by phone.
	 *
	 * @param phone wallet phone
	 * @return matching wallet
	 */
	@Override
	public Single<Wallet> findByPhone(String phone) {
		return requireWallet(phone);
	}

	/**
	 * Associates a debit card and its primary account with a wallet.
	 *
	 * @param walletId wallet identifier
	 * @param debitCardId debit card identifier
	 * @param primaryAccountId primary account identifier
	 * @return updated wallet
	 */
	@Override
	public Single<Wallet> associateCard(String walletId, String debitCardId, String primaryAccountId) {
		if (isBlank(debitCardId) || isBlank(primaryAccountId)) {
			return Single.error(new WalletRuleViolationException(
					"A debit card and its primary account are required"));
		}
		return persistencePort.findById(walletId)
				.switchIfEmpty(Maybe.error(new WalletNotFoundException("Wallet not found: " + walletId)))
				.toSingle()
				.map(wallet -> wallet.associateCard(debitCardId, primaryAccountId))
				.flatMap(persistencePort::save);
	}

	/**
	 * Transfers funds between two wallets using their internal balance.
	 *
	 * @param requestId idempotency identifier; generated when blank
	 * @param sourcePhone paying wallet phone
	 * @param targetPhone receiving wallet phone
	 * @param amount amount to transfer
	 * @return recorded transfer
	 */
	@Override
	public Single<WalletTransfer> transfer(
			String requestId, String sourcePhone, String targetPhone, BigDecimal amount) {
		if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
			return Single.error(new WalletRuleViolationException("Transfer amount must be positive"));
		}
		if (isBlank(sourcePhone) || isBlank(targetPhone)) {
			return Single.error(new WalletRuleViolationException("Both wallet phones are required"));
		}
		if (sourcePhone.equals(targetPhone)) {
			return Single.error(new WalletRuleViolationException(
					"Source and target wallets must be different"));
		}
		String id = normalize(requestId);
		return persistencePort.findTransferById(id)
				.switchIfEmpty(Maybe.defer(
						() -> executeTransfer(id, sourcePhone, targetPhone, amount).toMaybe()))
				.toSingle();
	}

	/**
	 * Loads wallet funds from the linked primary account.
	 *
	 * @param requestId idempotency identifier; generated when blank
	 * @param phone wallet phone
	 * @param amount amount to load
	 * @return pending operation
	 */
	@Override
	public Single<WalletOperation> load(String requestId, String walletId, BigDecimal amount) {
		String id = normalize(requestId);
		Single<WalletOperation> validation = validateFundsRequest(walletId, amount);
		if (validation != null) {
			return validation;
		}
		return persistencePort.findOperationById(id)
				.switchIfEmpty(Single.defer(() -> createOperation(id, walletId, LOAD, amount)).toMaybe())
				.toSingle();
	}

	/**
	 * Withdraws wallet funds into the linked primary account.
	 *
	 * @param requestId idempotency identifier; generated when blank
	 * @param phone wallet phone
	 * @param amount amount to withdraw
	 * @return pending operation
	 */
	@Override
	public Single<WalletOperation> withdraw(String requestId, String walletId, BigDecimal amount) {
		String id = normalize(requestId);
		Single<WalletOperation> validation = validateFundsRequest(walletId, amount);
		if (validation != null) {
			return validation;
		}
		return persistencePort.findOperationById(id)
				.switchIfEmpty(Single.defer(() -> createOperation(id, walletId, WITHDRAW, amount)).toMaybe())
				.toSingle();
	}

	/**
	 * Applies the account service result to a pending operation.
	 *
	 * @param requestId request identifier
	 * @param approved whether the account movement was approved
	 * @param reason outcome reason
	 * @return updated operation
	 */
	@Override
	public Single<WalletOperation> applyFundsResult(String requestId, boolean approved, String reason) {
		if (isBlank(requestId)) {
			return Single.error(new IllegalArgumentException("Request identifier is required"));
		}
		return persistencePort.findOperationById(requestId)
				.switchIfEmpty(Maybe.error(
						new WalletNotFoundException("Wallet operation not found: " + requestId)))
				.flatMapSingle(operation -> operation.isPending()
						? applyOutcome(operation, approved, reason)
						: Single.just(operation))
				.toSingle();
	}

	/**
	 * Finds a wallet operation by request identifier.
	 *
	 * @param requestId request identifier
	 * @return matching operation
	 */
	@Override
	public Single<WalletOperation> findOperation(String requestId) {
		if (isBlank(requestId)) {
			return Single.error(new IllegalArgumentException("Request identifier is required"));
		}
		return persistencePort.findOperationById(requestId)
				.switchIfEmpty(Maybe.error(
						new WalletNotFoundException("Wallet operation not found: " + requestId)))
				.toSingle();
	}

	/**
	 * Executes a wallet-to-wallet transfer after idempotency was checked.
	 *
	 * @param id request identifier
	 * @param sourcePhone paying wallet phone
	 * @param targetPhone receiving wallet phone
	 * @param amount amount to transfer
	 * @return saved transfer
	 */
	private Single<WalletTransfer> executeTransfer(
			String id, String sourcePhone, String targetPhone, BigDecimal amount) {
		return requireWallet(sourcePhone)
				.flatMap(source -> requireWallet(targetPhone)
						.flatMap(target -> applyTransfer(id, source, target, amount)));
	}

	/**
	 * Validates wallet state and persists both legs of a transfer atomically.
	 *
	 * @param id request identifier
	 * @param source paying wallet
	 * @param target receiving wallet
	 * @param amount amount to transfer
	 * @return saved transfer
	 */
	private Single<WalletTransfer> applyTransfer(
			String id, Wallet source, Wallet target, BigDecimal amount) {
		if (source.status() != WalletStatus.ACTIVE || target.status() != WalletStatus.ACTIVE) {
			return Single.error(new WalletRuleViolationException("Both wallets must be active"));
		}
		if (source.balance().compareTo(amount) < 0) {
			return Single.error(new WalletRuleViolationException("Insufficient wallet balance"));
		}
		Wallet updatedSource = source.withBalance(source.balance().subtract(amount));
		Wallet updatedTarget = target.withBalance(target.balance().add(amount));
		WalletTransfer transfer = new WalletTransfer(
				id, source.phone(), target.phone(), amount, Instant.now());
		return persistencePort.saveTransferWithWallets(updatedSource, updatedTarget, transfer)
				.doOnSuccess(eventPublisherPort::publishTransfer);
	}

	/**
	 * Creates a pending operation and reserves wallet funds for withdrawals.
	 *
	 * @param id request identifier
	 * @param phone wallet phone
	 * @param operation {@code LOAD} or {@code WITHDRAW}
	 * @param amount amount to move
	 * @return saved operation
	 */
	private Single<WalletOperation> createOperation(
			String id, String walletId, String operation, BigDecimal amount) {
		return persistencePort.findById(walletId)
				.switchIfEmpty(Maybe.error(new WalletNotFoundException("Wallet not found: " + walletId)))
				.toSingle()
				.flatMap(wallet -> {
			if (wallet.status() != WalletStatus.ACTIVE) {
				return Single.error(new WalletRuleViolationException("Wallet must be active"));
			}
			if (isBlank(wallet.primaryAccountId())) {
				return Single.error(new WalletRuleViolationException(
						"Wallet has no primary account associated"));
			}
			Instant now = Instant.now();
			WalletOperation pending = new WalletOperation(id, wallet.id(), wallet.primaryAccountId(),
					operation, amount, WalletOperationStatus.PENDING, null, now, now);
			if (LOAD.equals(operation)) {
				return persistencePort.saveOperation(pending)
						.doOnSuccess(eventPublisherPort::publishFundsRequest);
			}
			if (wallet.balance().compareTo(amount) < 0) {
				return Single.error(new WalletRuleViolationException("Insufficient wallet balance"));
			}
			Wallet debited = wallet.withBalance(wallet.balance().subtract(amount));
			return persistencePort.saveOperationWithWallet(debited, pending)
					.doOnSuccess(eventPublisherPort::publishFundsRequest);
		});
	}

	/**
	 * Credits a load or refunds a rejected withdrawal, then updates the operation.
	 *
	 * @param operation pending operation
	 * @param approved whether the account movement was approved
	 * @param reason outcome reason
	 * @return updated operation
	 */
	private Single<WalletOperation> applyOutcome(
			WalletOperation operation, boolean approved, String reason) {
		Instant now = Instant.now();
		boolean load = LOAD.equals(operation.operation());
		Maybe<WalletOperation> applied = persistencePort.findById(operation.walletId())
				.flatMapSingle(wallet -> {
					Wallet updated = wallet;
					if (approved && load) {
						updated = wallet.withBalance(wallet.balance().add(operation.amount()));
					}
					if (!approved && !load) {
						updated = wallet.withBalance(wallet.balance().add(operation.amount()));
					}
					WalletOperation next = approved
							? operation.approve(now)
							: operation.reject(reason, now);
					return persistencePort.applyOperationResult(updated, next);
				});
		return applied
				.switchIfEmpty(Single.defer(() -> persistencePort.saveOperation(approved
						? operation.approve(now)
						: operation.reject(reason, now))).toMaybe())
				.toSingle();
	}

	/**
	 * Validates the fields shared by load and withdraw requests.
	 *
	 * @param phone wallet phone
	 * @param amount amount to move
	 * @return an error signal when invalid, otherwise {@code null}
	 */
	private Single<WalletOperation> validateFundsRequest(String walletId, BigDecimal amount) {
		if (isBlank(walletId)) {
			return Single.error(new WalletRuleViolationException("Wallet identifier is required"));
		}
		if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
			return Single.error(new WalletRuleViolationException("Amount must be positive"));
		}
		return null;
	}

	/**
	 * Resolves a wallet or fails with a not-found error.
	 *
	 * @param phone wallet phone
	 * @return matching wallet
	 */
	private Single<Wallet> requireWallet(String phone) {
		if (isBlank(phone)) {
			return Single.error(new WalletNotFoundException("Wallet phone is required"));
		}
		return persistencePort.findByPhone(phone)
				.switchIfEmpty(Maybe.error(new WalletNotFoundException("Wallet not found: " + phone)))
				.toSingle();
	}

	/**
	 * Returns the supplied identifier or generates a new one.
	 *
	 * @param requestId caller-provided identifier, possibly blank
	 * @return non-blank identifier
	 */
	private String normalize(String requestId) {
		return isBlank(requestId)
				? UUID.randomUUID().toString().replace("-", "")
				: requestId.trim();
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
