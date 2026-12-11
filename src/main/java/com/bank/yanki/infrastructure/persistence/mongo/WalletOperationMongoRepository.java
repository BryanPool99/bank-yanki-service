package com.bank.yanki.infrastructure.persistence.mongo;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

/**
 * Reactive repository for asynchronous wallet funds operations.
 */
public interface WalletOperationMongoRepository
		extends ReactiveMongoRepository<WalletOperationDocument, String> {
}
