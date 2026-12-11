package com.bank.yanki.infrastructure.kafka;

import com.bank.yanki.application.port.in.WalletUseCase;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes wallet funds results published by the account service.
 */
@Component
public class WalletFundsResultConsumer {

	private static final Logger log = LoggerFactory.getLogger(WalletFundsResultConsumer.class);

	private final WalletUseCase useCase;

	private final ObjectMapper objectMapper;

	/**
	 * Creates the consumer.
	 *
	 * @param useCase wallet use case
	 * @param objectMapper JSON mapper
	 */
	public WalletFundsResultConsumer(WalletUseCase useCase, ObjectMapper objectMapper) {
		this.useCase = useCase;
		this.objectMapper = objectMapper;
	}

	/**
	 * Consumes one wallet funds result.
	 *
	 * @param payload JSON event
	 */
	@KafkaListener(topics = "${bank.kafka.topics.wallet-funds-result}")
	public void consume(String payload) {
		try {
			WalletFundsResultEvent event = objectMapper.readValue(payload, WalletFundsResultEvent.class);
			useCase.applyFundsResult(event.requestId(), event.approved(), event.reason())
					.blockingGet();
		} catch (Exception exception) {
			log.error("Could not process wallet funds result: {}", payload, exception);
		}
	}
}
