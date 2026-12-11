package com.bank.yanki.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bank.yanki.application.exception.WalletRuleViolationException;
import com.bank.yanki.application.port.out.WalletEventPublisherPort;
import com.bank.yanki.application.port.out.WalletPersistencePort;
import com.bank.yanki.domain.DocumentType;
import com.bank.yanki.domain.Wallet;
import com.bank.yanki.domain.WalletOperation;
import com.bank.yanki.domain.WalletOperationStatus;
import com.bank.yanki.domain.WalletStatus;
import com.bank.yanki.domain.WalletTransfer;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Verifies wallet registration, transfers, and account-backed funds movements.
 */
@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

	@Mock
	private WalletPersistencePort persistencePort;

	@Mock
	private WalletEventPublisherPort eventPublisherPort;

	private WalletService service() {
		return new WalletService(persistencePort, eventPublisherPort);
	}

	@Test
	void registerAndAssociateDebitCard() {
		Wallet wallet = wallet("wallet-1", "999111222", new BigDecimal("0.00"), null);
		when(persistencePort.findByPhone("999111222")).thenReturn(Maybe.empty());
		when(persistencePort.save(any(Wallet.class))).thenAnswer(invocation ->
				Single.just(invocation.getArgument(0)));

		service().register(DocumentType.DNI, "12345678", "999111222",
						"imei-1", "ana@example.com", null)
				.test()
				.assertValue(created -> "999111222".equals(created.phone()));

		when(persistencePort.findById("wallet-1")).thenReturn(Maybe.just(wallet));
		service().associateCard("wallet-1", "card-1", "account-1")
				.test()
				.assertValue(associated -> "card-1".equals(associated.debitCardId())
						&& "account-1".equals(associated.primaryAccountId()));
	}

	@Test
	void transfersPositiveAmountAndPublishesEvent() {
		Wallet source = wallet("wallet-1", "999111222", new BigDecimal("100.00"), "account-1");
		Wallet target = wallet("wallet-2", "988222333", new BigDecimal("0.00"), null);
		when(persistencePort.findTransferById("request-1")).thenReturn(Maybe.empty());
		when(persistencePort.findByPhone("999111222")).thenReturn(Maybe.just(source));
		when(persistencePort.findByPhone("988222333")).thenReturn(Maybe.just(target));
		when(persistencePort.saveTransferWithWallets(any(), any(), any()))
				.thenAnswer(invocation -> Single.just(invocation.getArgument(2)));

		service().transfer("request-1", "999111222", "988222333", new BigDecimal("25.00"))
				.test()
				.assertValue(transfer -> "request-1".equals(transfer.id())
						&& new BigDecimal("25.00").equals(transfer.amount()))
				.assertComplete()
				.assertNoErrors();

		verify(eventPublisherPort).publishTransfer(any(WalletTransfer.class));
	}

	@Test
	void transferIsIdempotentAndDoesNotPublishTwice() {
		WalletTransfer existing = new WalletTransfer("request-1", "999111222", "988222333",
				new BigDecimal("25.00"), Instant.now());
		when(persistencePort.findTransferById("request-1")).thenReturn(Maybe.just(existing));

		service().transfer("request-1", "999111222", "988222333", new BigDecimal("25.00"))
				.test()
				.assertValue(transfer -> transfer == existing)
				.assertComplete()
				.assertNoErrors();

		verify(persistencePort, never()).saveTransferWithWallets(any(), any(), any());
		verify(eventPublisherPort, never()).publishTransfer(any());
	}

	@Test
	void transferRejectsSameWallet() {
		assertThrows(WalletRuleViolationException.class, () -> service()
				.transfer("request-1", "999111222", "999111222", new BigDecimal("10.00"))
				.blockingGet());

		verify(persistencePort, never()).saveTransferWithWallets(any(), any(), any());
	}

	@Test
	void loadCreatesPendingOperationAndPublishesRequest() {
		Wallet wallet = wallet("wallet-1", "999111222", new BigDecimal("10.00"), "account-1");
		when(persistencePort.findOperationById("request-1")).thenReturn(Maybe.empty());
		when(persistencePort.findById("wallet-1")).thenReturn(Maybe.just(wallet));
		when(persistencePort.saveOperation(any(WalletOperation.class)))
				.thenAnswer(invocation -> Single.just(invocation.getArgument(0)));

		service().load("request-1", "wallet-1", new BigDecimal("50.00"))
				.test()
				.assertValue(operation -> operation.status() == WalletOperationStatus.PENDING
						&& "LOAD".equals(operation.operation())
						&& "account-1".equals(operation.accountId()))
				.assertComplete()
				.assertNoErrors();

		verify(eventPublisherPort).publishFundsRequest(any(WalletOperation.class));
	}

	@Test
	void loadRequiresPrimaryAccount() {
		Wallet wallet = wallet("wallet-1", "999111222", new BigDecimal("10.00"), null);
		when(persistencePort.findOperationById("request-1")).thenReturn(Maybe.empty());
		when(persistencePort.findById("wallet-1")).thenReturn(Maybe.just(wallet));

		assertThrows(WalletRuleViolationException.class, () -> service()
				.load("request-1", "wallet-1", new BigDecimal("50.00"))
				.blockingGet());

		verify(persistencePort, never()).saveOperation(any(WalletOperation.class));
	}

	@Test
	void withdrawDebitsWalletAndPublishesRequest() {
		Wallet wallet = wallet("wallet-1", "999111222", new BigDecimal("100.00"), "account-1");
		when(persistencePort.findOperationById("request-1")).thenReturn(Maybe.empty());
		when(persistencePort.findById("wallet-1")).thenReturn(Maybe.just(wallet));
		when(persistencePort.saveOperationWithWallet(any(Wallet.class), any(WalletOperation.class)))
				.thenAnswer(invocation -> Single.just(invocation.getArgument(1)));

		service().withdraw("request-1", "wallet-1", new BigDecimal("40.00"))
				.test()
				.assertValue(operation -> operation.status() == WalletOperationStatus.PENDING
						&& "WITHDRAW".equals(operation.operation()))
				.assertComplete()
				.assertNoErrors();

		ArgumentCaptor<Wallet> debited = ArgumentCaptor.forClass(Wallet.class);
		verify(persistencePort).saveOperationWithWallet(debited.capture(), any(WalletOperation.class));
		assertEquals(new BigDecimal("60.00"), debited.getValue().balance());
		verify(eventPublisherPort).publishFundsRequest(any(WalletOperation.class));
	}

	@Test
	void withdrawRejectsInsufficientBalance() {
		Wallet wallet = wallet("wallet-1", "999111222", new BigDecimal("10.00"), "account-1");
		when(persistencePort.findOperationById("request-1")).thenReturn(Maybe.empty());
		when(persistencePort.findById("wallet-1")).thenReturn(Maybe.just(wallet));

		assertThrows(WalletRuleViolationException.class, () -> service()
				.withdraw("request-1", "wallet-1", new BigDecimal("50.00"))
				.blockingGet());

		verify(persistencePort, never()).saveOperationWithWallet(any(), any());
	}

	@Test
	void applyApprovedLoadCreditsWallet() {
		Wallet wallet = wallet("wallet-1", "999111222", new BigDecimal("100.00"), "account-1");
		WalletOperation pending = operation("request-1", "LOAD", new BigDecimal("50.00"),
				WalletOperationStatus.PENDING);
		when(persistencePort.findOperationById("request-1")).thenReturn(Maybe.just(pending));
		when(persistencePort.findById("wallet-1")).thenReturn(Maybe.just(wallet));
		when(persistencePort.applyOperationResult(any(Wallet.class), any(WalletOperation.class)))
				.thenAnswer(invocation -> Single.just(invocation.getArgument(1)));

		service().applyFundsResult("request-1", true, "APPROVED")
				.test()
				.assertValue(operation -> operation.status() == WalletOperationStatus.APPROVED)
				.assertComplete()
				.assertNoErrors();

		ArgumentCaptor<Wallet> credited = ArgumentCaptor.forClass(Wallet.class);
		verify(persistencePort).applyOperationResult(credited.capture(), any(WalletOperation.class));
		assertEquals(new BigDecimal("150.00"), credited.getValue().balance());
	}

	@Test
	void applyRejectedWithdrawRefundsWallet() {
		Wallet wallet = wallet("wallet-1", "999111222", new BigDecimal("60.00"), "account-1");
		WalletOperation pending = operation("request-1", "WITHDRAW", new BigDecimal("40.00"),
				WalletOperationStatus.PENDING);
		when(persistencePort.findOperationById("request-1")).thenReturn(Maybe.just(pending));
		when(persistencePort.findById("wallet-1")).thenReturn(Maybe.just(wallet));
		when(persistencePort.applyOperationResult(any(Wallet.class), any(WalletOperation.class)))
				.thenAnswer(invocation -> Single.just(invocation.getArgument(1)));

		service().applyFundsResult("request-1", false, "INSUFFICIENT_FUNDS")
				.test()
				.assertValue(operation -> operation.status() == WalletOperationStatus.REJECTED
						&& "INSUFFICIENT_FUNDS".equals(operation.reason()))
				.assertComplete()
				.assertNoErrors();

		ArgumentCaptor<Wallet> refunded = ArgumentCaptor.forClass(Wallet.class);
		verify(persistencePort).applyOperationResult(refunded.capture(), any(WalletOperation.class));
		assertEquals(new BigDecimal("100.00"), refunded.getValue().balance());
	}

	@Test
	void applyResultIsIdempotentForSettledOperation() {
		WalletOperation approved = operation("request-1", "LOAD", new BigDecimal("50.00"),
				WalletOperationStatus.APPROVED);
		when(persistencePort.findOperationById("request-1")).thenReturn(Maybe.just(approved));

		service().applyFundsResult("request-1", true, "APPROVED")
				.test()
				.assertValue(operation -> operation.status() == WalletOperationStatus.APPROVED)
				.assertComplete()
				.assertNoErrors();

		verify(persistencePort, never()).applyOperationResult(any(), any());
		verify(persistencePort, never()).saveOperation(any(WalletOperation.class));
	}

	private Wallet wallet(String id, String phone, BigDecimal balance, String primaryAccountId) {
		return new Wallet(id, DocumentType.DNI, "12345678", phone, "imei-1",
				"ana@example.com", balance, null, primaryAccountId, WalletStatus.ACTIVE);
	}

	private WalletOperation operation(
			String id, String type, BigDecimal amount, WalletOperationStatus status) {
		return new WalletOperation(id, "wallet-1", "account-1", type, amount, status,
				null, Instant.now(), Instant.now());
	}
}
