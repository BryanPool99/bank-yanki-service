package com.bank.yanki.application.port.out;

import com.bank.yanki.domain.Wallet;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;

public interface WalletPersistencePort {

	Single<Wallet> save(Wallet wallet);

	Maybe<Wallet> findById(String id);

	Maybe<Wallet> findByPhone(String phone);
}
