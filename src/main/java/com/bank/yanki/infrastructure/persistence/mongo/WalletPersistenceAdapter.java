package com.bank.yanki.infrastructure.persistence.mongo;

import com.bank.yanki.application.port.out.WalletPersistencePort;
import com.bank.yanki.domain.Wallet;
import com.bank.yanki.domain.WalletOperation;
import com.bank.yanki.domain.WalletOperationStatus;
import com.bank.yanki.domain.WalletTransfer;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

/**
 * MongoDB adapter for wallets, transfers, and asynchronous operations.
 */
@Component
@RequiredArgsConstructor
public class WalletPersistenceAdapter implements WalletPersistencePort {

	private final WalletMongoRepository walletRepository;

	private final WalletTransferMongoRepository transferRepository;

	private final WalletOperationMongoRepository operationRepository;

	private final TransactionalOperator transactionalOperator;

	@Override
	public Single<Wallet> save(Wallet wallet) {
		return Single.fromPublisher(walletRepository.save(toDocument(wallet))).map(this::toDomain);
	}

	@Override
	public Maybe<Wallet> findById(String id) {
		return Maybe.fromPublisher(walletRepository.findById(id)).map(this::toDomain);
	}

	@Override
	public Maybe<Wallet> findByPhone(String phone) {
		return Maybe.fromPublisher(walletRepository.findByPhone(phone)).map(this::toDomain);
	}

	@Override
	public Maybe<WalletTransfer> findTransferById(String id) {
		return Maybe.fromPublisher(transferRepository.findById(id)).map(this::toDomain);
	}

	@Override
	public Single<WalletTransfer> saveTransferWithWallets(
			Wallet source, Wallet target, WalletTransfer transfer) {
		return inTransaction(walletRepository.save(toDocument(source))
				.then(walletRepository.save(toDocument(target)))
				.then(transferRepository.save(toDocument(transfer))))
				.map(this::toDomain);
	}

	@Override
	public Maybe<WalletOperation> findOperationById(String id) {
		return Maybe.fromPublisher(operationRepository.findById(id)).map(this::toDomain);
	}

	@Override
	public Single<WalletOperation> saveOperation(WalletOperation operation) {
		return Single.fromPublisher(operationRepository.save(toDocument(operation)))
				.map(this::toDomain);
	}

	@Override
	public Single<WalletOperation> saveOperationWithWallet(
			Wallet wallet, WalletOperation operation) {
		return inTransaction(walletRepository.save(toDocument(wallet))
				.then(operationRepository.save(toDocument(operation))))
				.map(this::toDomain);
	}

	@Override
	public Single<WalletOperation> applyOperationResult(
			Wallet wallet, WalletOperation operation) {
		return inTransaction(walletRepository.save(toDocument(wallet))
				.then(operationRepository.save(toDocument(operation))))
				.map(this::toDomain);
	}

	/**
	 * Runs a reactive sequence inside a MongoDB transaction.
	 *
	 * @param publisher sequence to execute
	 * @param <T> result type
	 * @return transactional result
	 */
	private <T> Single<T> inTransaction(Mono<T> mono) {
		return Single.fromPublisher(transactionalOperator.transactional(mono));
	}

	private WalletDocument toDocument(Wallet wallet) {
		return new WalletDocument(wallet.id(), wallet.documentType(), wallet.documentNumber(),
				wallet.phone(), wallet.imei(), wallet.email(), wallet.balance(),
				wallet.debitCardId(), wallet.primaryAccountId(), wallet.status());
	}

	private Wallet toDomain(WalletDocument document) {
		return new Wallet(document.getId(), document.getDocumentType(), document.getDocumentNumber(),
				document.getPhone(), document.getImei(), document.getEmail(), document.getBalance(),
				document.getDebitCardId(), document.getPrimaryAccountId(), document.getStatus());
	}

	private WalletTransferDocument toDocument(WalletTransfer transfer) {
		return new WalletTransferDocument(transfer.id(), transfer.sourcePhone(),
				transfer.targetPhone(), transfer.amount(), transfer.occurredAt());
	}

	private WalletTransfer toDomain(WalletTransferDocument document) {
		return new WalletTransfer(document.getId(), document.getSourcePhone(),
				document.getTargetPhone(), document.getAmount(), document.getOccurredAt());
	}

	private WalletOperationDocument toDocument(WalletOperation operation) {
		return new WalletOperationDocument(operation.id(), operation.walletId(),
				operation.accountId(), operation.operation(), operation.amount(),
				operation.status().name(), operation.reason(), operation.createdAt(),
				operation.updatedAt());
	}

	private WalletOperation toDomain(WalletOperationDocument document) {
		return new WalletOperation(document.getId(), document.getWalletId(), document.getAccountId(),
				document.getOperation(), document.getAmount(),
				WalletOperationStatus.valueOf(document.getStatus()), document.getReason(),
				document.getCreatedAt(), document.getUpdatedAt());
	}

}
