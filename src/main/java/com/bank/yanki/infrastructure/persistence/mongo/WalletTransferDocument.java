package com.bank.yanki.infrastructure.persistence.mongo;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * MongoDB representation of a wallet-to-wallet transfer.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "wallet_transfers")
public class WalletTransferDocument {

	@Id
	private String id;
	private String sourcePhone;
	private String targetPhone;
	private BigDecimal amount;
	private Instant occurredAt;
}
