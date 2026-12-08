package com.bank.yanki.application.service;

import com.bank.yanki.application.port.in.WalletUseCase;
import com.bank.yanki.application.port.out.WalletEventPublisherPort;
import com.bank.yanki.application.port.out.WalletPersistencePort;
import com.bank.yanki.domain.DocumentType;
import com.bank.yanki.domain.Wallet;
import com.bank.yanki.domain.WalletStatus;
import com.bank.yanki.domain.WalletTransfer;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WalletService implements WalletUseCase {

	private final WalletPersistencePort persistencePort;
	private final WalletEventPublisherPort eventPublisherPort;

	@Override
	public Single<Wallet> register(
			DocumentType documentType,
			String documentNumber,
			String phone,
			String imei,
			String email,
			String debitCardId) {
		if (documentType == null || documentNumber == null || documentNumber.isBlank()
				|| phone == null || phone.isBlank()
				|| imei == null || imei.isBlank()
				|| email == null || email.isBlank()) {
			return Single.error(new IllegalArgumentException("Wallet registration fields are required"));
		}
		return persistencePort.findByPhone(phone)
				.isEmpty()
				.flatMap(empty -> Boolean.TRUE.equals(empty)
						? persistencePort.save(new Wallet(null, documentType, documentNumber, phone,
								imei, email, BigDecimal.ZERO, debitCardId, null, WalletStatus.ACTIVE))
						: Single.error(new IllegalArgumentException("Phone is already registered")));
	}

	@Override
	public Single<Wallet> findByPhone(String phone) {
		return persistencePort.findByPhone(phone)
				.switchIfEmpty(Maybe.error(new IllegalArgumentException("Wallet not found: " + phone)))
				.toSingle();
	}

	@Override
	public Single<Wallet> associateCard(String walletId, String debitCardId, String primaryAccountId) {
		return persistencePort.findById(walletId)
				.switchIfEmpty(Maybe.error(new IllegalArgumentException("Wallet not found: " + walletId)))
				.toSingle()
				.map(wallet -> wallet.associateCard(debitCardId, primaryAccountId))
				.flatMap(persistencePort::save);
	}

	@Override
	public Single<WalletTransfer> transfer(String sourcePhone, String targetPhone, BigDecimal amount) {
		if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
			return Single.error(new IllegalArgumentException("Transfer amount must be positive"));
		}
		return findByPhone(sourcePhone)
				.flatMap(source -> findByPhone(targetPhone)
						.flatMap(target -> transferWallets(source, target, amount)));
	}

	private Single<WalletTransfer> transferWallets(Wallet source, Wallet target, BigDecimal amount) {
		if (source.status() != WalletStatus.ACTIVE || target.status() != WalletStatus.ACTIVE) {
			return Single.error(new IllegalStateException("Both wallets must be active"));
		}
		if (source.balance().compareTo(amount) < 0) {
			return Single.error(new IllegalArgumentException("Insufficient wallet balance"));
		}
		Wallet updatedSource = source.withBalance(source.balance().subtract(amount));
		Wallet updatedTarget = target.withBalance(target.balance().add(amount));
		return persistencePort.save(updatedSource)
				.flatMap(savedSource -> persistencePort.save(updatedTarget)
						.map(savedTarget -> new WalletTransfer(
								UUID.randomUUID().toString(),
								savedSource.phone(),
								savedTarget.phone(),
								amount,
								Instant.now())))
				.doOnSuccess(eventPublisherPort::publishTransfer);
	}
}
