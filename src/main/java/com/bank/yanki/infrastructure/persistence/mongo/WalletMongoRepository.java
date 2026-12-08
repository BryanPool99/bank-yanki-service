package com.bank.yanki.infrastructure.persistence.mongo;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Mono;

public interface WalletMongoRepository extends ReactiveMongoRepository<WalletDocument, String> {

	Mono<WalletDocument> findByPhone(String phone);
}
