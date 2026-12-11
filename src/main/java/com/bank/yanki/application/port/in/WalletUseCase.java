package com.bank.yanki.application.port.in;

import com.bank.yanki.domain.DocumentType;
import com.bank.yanki.domain.Wallet;
import com.bank.yanki.domain.WalletOperation;
import com.bank.yanki.domain.WalletTransfer;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;

/**
 * Defines the wallet operations exposed to the REST layer.
 */
public interface WalletUseCase {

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
	Single<Wallet> register(
			DocumentType documentType,
			String documentNumber,
			String phone,
			String imei,
			String email,
			String debitCardId);

	/**
	 * Finds a wallet by phone.
	 *
	 * @param phone wallet phone
	 * @return matching wallet
	 */
	Single<Wallet> findByPhone(String phone);

	/**
	 * Associates a debit card and its primary account with a wallet.
	 *
	 * @param walletId wallet identifier
	 * @param debitCardId debit card identifier
	 * @param primaryAccountId primary account identifier
	 * @return updated wallet
	 */
	Single<Wallet> associateCard(String walletId, String debitCardId, String primaryAccountId);

	/**
	 * Transfers funds between two wallets using their internal balance.
	 *
	 * @param requestId idempotency identifier; generated when blank
	 * @param sourcePhone paying wallet phone
	 * @param targetPhone receiving wallet phone
	 * @param amount amount to transfer
	 * @return recorded transfer
	 */
	Single<WalletTransfer> transfer(String requestId, String sourcePhone, String targetPhone, BigDecimal amount);

	/**
	 * Loads wallet funds from the linked primary account.
	 *
	 * @param requestId idempotency identifier; generated when blank
	 * @param walletId wallet identifier
	 * @param amount amount to load
	 * @return pending operation
	 */
	Single<WalletOperation> load(String requestId, String walletId, BigDecimal amount);

	/**
	 * Withdraws wallet funds into the linked primary account.
	 *
	 * @param requestId idempotency identifier; generated when blank
	 * @param walletId wallet identifier
	 * @param amount amount to withdraw
	 * @return pending operation
	 */
	Single<WalletOperation> withdraw(String requestId, String walletId, BigDecimal amount);

	/**
	 * Applies the account service result to a pending operation.
	 *
	 * @param requestId request identifier
	 * @param approved whether the account movement was approved
	 * @param reason outcome reason
	 * @return updated operation
	 */
	Single<WalletOperation> applyFundsResult(String requestId, boolean approved, String reason);

	/**
	 * Finds a wallet operation by request identifier.
	 *
	 * @param requestId request identifier
	 * @return matching operation
	 */
	Single<WalletOperation> findOperation(String requestId);
}
