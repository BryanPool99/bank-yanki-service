package com.bank.yanki.application.port.in;

import com.bank.yanki.domain.DocumentType;
import com.bank.yanki.domain.Wallet;
import com.bank.yanki.domain.WalletTransfer;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;

public interface WalletUseCase {

	Single<Wallet> register(
			DocumentType documentType,
			String documentNumber,
			String phone,
			String imei,
			String email,
			String debitCardId);

	Single<Wallet> findByPhone(String phone);

	Single<Wallet> associateCard(String walletId, String debitCardId, String primaryAccountId);

	Single<WalletTransfer> transfer(String sourcePhone, String targetPhone, BigDecimal amount);
}
