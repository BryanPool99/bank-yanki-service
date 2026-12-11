package com.bank.yanki.infrastructure.persistence.mongo;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

/**
 * Reactive repository for wallet-to-wallet transfers.
 */
public interface WalletTransferMongoRepository
		extends ReactiveMongoRepository<WalletTransferDocument, String> {
}
