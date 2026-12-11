package com.bank.yanki.infrastructure.persistence.mongo;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.ReactiveMongoDatabaseFactory;
import org.springframework.data.mongodb.ReactiveMongoTransactionManager;
import org.springframework.transaction.reactive.TransactionalOperator;

/**
 * Enables multi-document transactions for wallet and operation updates.
 */
@Configuration
public class MongoTransactionConfig {

	/**
	 * Creates the reactive MongoDB transaction manager.
	 *
	 * @param factory reactive Mongo database factory
	 * @return transaction manager
	 */
	@Bean
	public ReactiveMongoTransactionManager reactiveMongoTransactionManager(
			ReactiveMongoDatabaseFactory factory) {
		return new ReactiveMongoTransactionManager(factory);
	}

	/**
	 * Creates the transactional operator used by persistence adapters.
	 *
	 * @param transactionManager reactive transaction manager
	 * @return transactional operator
	 */
	@Bean
	public TransactionalOperator transactionalOperator(
			ReactiveMongoTransactionManager transactionManager) {
		return TransactionalOperator.create(transactionManager);
	}
}
