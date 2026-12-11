package com.bank.yanki.infrastructure.rest;

import com.bank.yanki.application.port.in.WalletUseCase;
import com.bank.yanki.application.service.CatalogService;
import com.bank.yanki.domain.DocumentType;
import com.bank.yanki.domain.Wallet;
import com.bank.yanki.domain.WalletOperation;
import com.bank.yanki.domain.WalletTransfer;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes wallet registration, transfers, and account-backed funds movements.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class WalletController {

	private final WalletUseCase useCase;

	private final CatalogService catalogService;

	@PostMapping("/wallets")
	public Single<ResponseEntity<WalletResponse>> register(@RequestBody WalletRequest request) {
		DocumentType documentType = DocumentType.valueOf(request.documentType().toUpperCase());
		return useCase.register(documentType, request.documentNumber(), request.phone(),
						request.imei(), request.email(), request.debitCardId())
				.map(wallet -> ResponseEntity.status(HttpStatus.CREATED).body(toWallet(wallet)));
	}

	@GetMapping("/wallets/phone/{phone}")
	public Single<ResponseEntity<WalletResponse>> findByPhone(@PathVariable String phone) {
		return useCase.findByPhone(phone).map(wallet -> ResponseEntity.ok(toWallet(wallet)));
	}

	@PatchMapping("/wallets/{id}/associate-card")
	public Single<ResponseEntity<WalletResponse>> associateCard(
			@PathVariable String id, @RequestBody DebitCardAssociationRequest request) {
		return useCase.associateCard(id, request.debitCardId(), request.primaryAccountId())
				.map(wallet -> ResponseEntity.ok(toWallet(wallet)));
	}

	@PostMapping("/wallets/transfers")
	public Single<ResponseEntity<TransferResponse>> transfer(@RequestBody TransferRequest request) {
		return useCase.transfer(request.requestId(), request.sourcePhone(),
						request.targetPhone(), request.amount())
				.map(transfer -> ResponseEntity.ok(toTransfer(transfer)));
	}

	@PostMapping("/wallets/{id}/funds/load")
	public Single<ResponseEntity<OperationResponse>> load(
			@PathVariable String id, @RequestBody WalletFundsRequest request) {
		return useCase.load(request.requestId(), id, request.amount())
				.map(operation -> ResponseEntity.status(HttpStatus.ACCEPTED)
						.body(toOperation(operation)));
	}

	@PostMapping("/wallets/{id}/funds/withdraw")
	public Single<ResponseEntity<OperationResponse>> withdraw(
			@PathVariable String id, @RequestBody WalletFundsRequest request) {
		return useCase.withdraw(request.requestId(), id, request.amount())
				.map(operation -> ResponseEntity.status(HttpStatus.ACCEPTED)
						.body(toOperation(operation)));
	}

	@GetMapping("/wallets/operations/{requestId}")
	public Single<ResponseEntity<OperationResponse>> findOperation(@PathVariable String requestId) {
		return useCase.findOperation(requestId)
				.map(operation -> ResponseEntity.ok(toOperation(operation)));
	}

	@GetMapping("/catalogs/document-types")
	public Single<ResponseEntity<List<String>>> documentTypes() {
		return Single.fromCallable(catalogService::documentTypes).map(ResponseEntity::ok);
	}

	private WalletResponse toWallet(Wallet wallet) {
		return new WalletResponse(wallet.id(), wallet.documentType().name(),
				wallet.documentNumber(), wallet.phone(), wallet.imei(), wallet.email(),
				wallet.balance(), wallet.debitCardId(), wallet.primaryAccountId(),
				wallet.status().name());
	}

	private TransferResponse toTransfer(WalletTransfer transfer) {
		return new TransferResponse(transfer.id(), transfer.sourcePhone(), transfer.targetPhone(),
				transfer.amount(), transfer.occurredAt());
	}

	private OperationResponse toOperation(WalletOperation operation) {
		return new OperationResponse(operation.id(), operation.walletId(), operation.accountId(),
				operation.operation(), operation.amount(), operation.status().name(),
				operation.reason(), operation.createdAt(), operation.updatedAt());
	}

	public record WalletRequest(
			String documentType,
			String documentNumber,
			String phone,
			String imei,
			String email,
			String debitCardId) {
	}

	public record DebitCardAssociationRequest(String debitCardId, String primaryAccountId) {
	}

	public record TransferRequest(
			String requestId,
			String sourcePhone,
			String targetPhone,
			BigDecimal amount) {
	}

	public record WalletFundsRequest(String requestId, BigDecimal amount) {
	}

	public record WalletResponse(
			String id,
			String documentType,
			String documentNumber,
			String phone,
			String imei,
			String email,
			BigDecimal balance,
			String debitCardId,
			String primaryAccountId,
			String status) {
	}

	public record TransferResponse(
			String id,
			String sourcePhone,
			String targetPhone,
			BigDecimal amount,
			Instant occurredAt) {
	}

	public record OperationResponse(
			String requestId,
			String walletId,
			String accountId,
			String operation,
			BigDecimal amount,
			String status,
			String reason,
			Instant createdAt,
			Instant updatedAt) {
	}
}
