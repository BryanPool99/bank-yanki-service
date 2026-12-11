package com.bank.yanki.application.port.out;

import com.bank.yanki.domain.Wallet;
import com.bank.yanki.domain.WalletOperation;
import com.bank.yanki.domain.WalletTransfer;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;

/**
 * Persistence boundary for wallets, transfers, and asynchronous operations.
 */
public interface WalletPersistencePort {

	/**
	 * Saves a wallet.
	 *
	 * @param wallet wallet to persist
	 * @return saved wallet
	 */
	Single<Wallet> save(Wallet wallet);

	/**
	 * Finds a wallet by identifier.
	 *
	 * @param id wallet identifier
	 * @return matching wallet when present
	 */
	Maybe<Wallet> findById(String id);

	/**
	 * Finds a wallet by phone.
	 *
	 * @param phone wallet phone
	 * @return matching wallet when present
	 */
	Maybe<Wallet> findByPhone(String phone);

	/**
	 * Finds a transfer by idempotency identifier.
	 *
	 * @param id request identifier
	 * @return matching transfer when present
	 */
	Maybe<WalletTransfer> findTransferById(String id);

	/**
	 * Saves both updated wallets and the transfer atomically.
	 *
	 * @param source updated source wallet
	 * @param target updated target wallet
	 * @param transfer transfer record
	 * @return saved transfer
	 */
	Single<WalletTransfer> saveTransferWithWallets(Wallet source, Wallet target, WalletTransfer transfer);

	/**
	 * Finds a wallet operation by idempotency identifier.
	 *
	 * @param id request identifier
	 * @return matching operation when present
	 */
	Maybe<WalletOperation> findOperationById(String id);

	/**
	 * Saves a wallet operation.
	 *
	 * @param operation operation to persist
	 * @return saved operation
	 */
	Single<WalletOperation> saveOperation(WalletOperation operation);

	/**
	 * Saves the debited wallet and its pending operation atomically.
	 *
	 * @param wallet updated wallet
	 * @param operation operation to persist
	 * @return saved operation
	 */
	Single<WalletOperation> saveOperationWithWallet(Wallet wallet, WalletOperation operation);

	/**
	 * Saves the wallet balance and the operation status atomically.
	 *
	 * @param wallet updated wallet
	 * @param operation updated operation
	 * @return saved operation
	 */
	Single<WalletOperation> applyOperationResult(Wallet wallet, WalletOperation operation);
}
