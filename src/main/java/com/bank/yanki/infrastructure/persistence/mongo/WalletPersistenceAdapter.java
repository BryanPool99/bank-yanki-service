package com.bank.yanki.infrastructure.persistence.mongo;

import com.bank.yanki.application.port.out.WalletPersistencePort;
import com.bank.yanki.domain.Wallet;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WalletPersistenceAdapter implements WalletPersistencePort {

	private final WalletMongoRepository repository;

	@Override
	public Single<Wallet> save(Wallet wallet) {
		WalletDocument document = new WalletDocument(wallet.id(), wallet.documentType(),
				wallet.documentNumber(), wallet.phone(), wallet.imei(), wallet.email(),
				wallet.balance(), wallet.debitCardId(), wallet.primaryAccountId(), wallet.status());
		return Single.fromPublisher(repository.save(document)).map(this::toDomain);
	}

	@Override
	public Maybe<Wallet> findById(String id) {
		return Maybe.fromPublisher(repository.findById(id)).map(this::toDomain);
	}

	@Override
	public Maybe<Wallet> findByPhone(String phone) {
		return Maybe.fromPublisher(repository.findByPhone(phone)).map(this::toDomain);
	}

	private Wallet toDomain(WalletDocument document) {
		return new Wallet(document.getId(), document.getDocumentType(), document.getDocumentNumber(),
				document.getPhone(), document.getImei(), document.getEmail(), document.getBalance(),
				document.getDebitCardId(), document.getPrimaryAccountId(), document.getStatus());
	}
}
