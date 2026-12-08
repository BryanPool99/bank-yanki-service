package com.bank.yanki.application.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bank.yanki.application.port.out.WalletEventPublisherPort;
import com.bank.yanki.application.port.out.WalletPersistencePort;
import com.bank.yanki.domain.DocumentType;
import com.bank.yanki.domain.Wallet;
import com.bank.yanki.domain.WalletStatus;
import com.bank.yanki.domain.WalletTransfer;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

	@Mock
	private WalletPersistencePort persistencePort;

	@Mock
	private WalletEventPublisherPort eventPublisherPort;

	@Test
	void registerAndAssociateDebitCard() {
		Wallet wallet = new Wallet("wallet-1", DocumentType.DNI, "12345678",
				"999111222", "imei-1", "ana@example.com", BigDecimal.ZERO,
				null, null, WalletStatus.ACTIVE);
		when(persistencePort.findByPhone("999111222")).thenReturn(Maybe.empty());
		when(persistencePort.save(any(Wallet.class))).thenAnswer(invocation ->
				Single.just(invocation.getArgument(0)));
		WalletService service = new WalletService(persistencePort, eventPublisherPort);

		service.register(DocumentType.DNI, "12345678", "999111222",
						"imei-1", "ana@example.com", null)
				.test()
				.assertValue(created -> "999111222".equals(created.phone()));

		when(persistencePort.findById("wallet-1")).thenReturn(Maybe.just(wallet));
		service.associateCard("wallet-1", "card-1", "account-1")
				.test()
				.assertValue(associated -> "card-1".equals(associated.debitCardId())
						&& "account-1".equals(associated.primaryAccountId()));
	}

	@Test
	void transfersPositiveAmountAndPublishesEvent() {
		Wallet source = new Wallet("wallet-1", DocumentType.DNI, "12345678",
				"999111222", "imei-1", "ana@example.com", new BigDecimal("100"),
				null, null, WalletStatus.ACTIVE);
		Wallet target = new Wallet("wallet-2", DocumentType.PASSPORT, "AA123",
				"988222333", "imei-2", "luis@example.com", BigDecimal.ZERO,
				null, null, WalletStatus.ACTIVE);
		when(persistencePort.findByPhone("999111222")).thenReturn(Maybe.just(source));
		when(persistencePort.findByPhone("988222333")).thenReturn(Maybe.just(target));
		when(persistencePort.save(any(Wallet.class))).thenAnswer(invocation ->
				Single.just(invocation.getArgument(0)));
		WalletService service = new WalletService(persistencePort, eventPublisherPort);

		service.transfer("999111222", "988222333", new BigDecimal("25"))
				.test()
				.assertValue(transfer -> "25".equals(transfer.amount().toPlainString()));
		verify(eventPublisherPort).publishTransfer(any(WalletTransfer.class));
	}
}
