package com.bank.yanki.domain;

import java.math.BigDecimal;

public record Wallet(
		String id,
		DocumentType documentType,
		String documentNumber,
		String phone,
		String imei,
		String email,
		BigDecimal balance,
		String debitCardId,
		String primaryAccountId,
		WalletStatus status) {

	public Wallet associateCard(String cardId, String accountId) {
		return new Wallet(id, documentType, documentNumber, phone, imei, email,
				balance, cardId, accountId, status);
	}

	public Wallet withBalance(BigDecimal newBalance) {
		return new Wallet(id, documentType, documentNumber, phone, imei, email,
				newBalance, debitCardId, primaryAccountId, status);
	}
}
