package com.bank.yanki.infrastructure.kafka;

import com.bank.yanki.application.port.out.WalletEventPublisherPort;
import com.bank.yanki.domain.WalletOperation;
import com.bank.yanki.domain.WalletTransfer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Publishes wallet events to Kafka.
 */
@Component
public class KafkaWalletEventPublisher implements WalletEventPublisherPort {

	private final KafkaTemplate<String, Object> kafkaTemplate;

	private final String transferTopic;

	private final String fundsTopic;

	/**
	 * Creates the publisher with the configured topics.
	 *
	 * @param kafkaTemplate Kafka template
	 * @param transferTopic wallet-transfer topic
	 * @param fundsTopic wallet-funds topic
	 */
	public KafkaWalletEventPublisher(
			KafkaTemplate<String, Object> kafkaTemplate,
			@Value("${bank.kafka.topics.yanki-transfer}") String transferTopic,
			@Value("${bank.kafka.topics.wallet-funds}") String fundsTopic) {
		this.kafkaTemplate = kafkaTemplate;
		this.transferTopic = transferTopic;
		this.fundsTopic = fundsTopic;
	}

	@Override
	public void publishTransfer(WalletTransfer transfer) {
		kafkaTemplate.send(transferTopic, transfer.targetPhone(),
				new YankiTransferEvent(transfer.id(), transfer.sourcePhone(),
						transfer.targetPhone(), transfer.amount(), transfer.occurredAt()));
	}

	@Override
	public void publishFundsRequest(WalletOperation operation) {
		kafkaTemplate.send(fundsTopic, operation.accountId(),
				new YankiWalletFundsEvent(operation.id(), operation.walletId(),
						operation.accountId(), operation.operation(), operation.amount(),
						operation.createdAt()));
	}
}
