package com.bank.yanki.infrastructure.kafka;

import com.bank.yanki.application.port.out.WalletEventPublisherPort;
import com.bank.yanki.domain.WalletTransfer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaWalletEventPublisher implements WalletEventPublisherPort {

	private final KafkaTemplate<String, Object> kafkaTemplate;
	private final String topic;

	public KafkaWalletEventPublisher(
			KafkaTemplate<String, Object> kafkaTemplate,
			@Value("${bank.kafka.topics.yanki-transfer}") String topic) {
		this.kafkaTemplate = kafkaTemplate;
		this.topic = topic;
	}

	@Override
	public void publishTransfer(WalletTransfer transfer) {
		kafkaTemplate.send(topic, transfer.targetPhone(),
				new YankiTransferEvent(transfer.id(), transfer.sourcePhone(),
						transfer.targetPhone(), transfer.amount(), transfer.occurredAt()));
	}
}
