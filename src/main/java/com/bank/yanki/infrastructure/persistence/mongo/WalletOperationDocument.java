package com.bank.yanki.infrastructure.persistence.mongo;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * MongoDB representation of an asynchronous wallet funds operation.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "wallet_operations")
public class WalletOperationDocument {

	@Id
	private String id;
	private String walletId;
	private String accountId;
	private String operation;
	private BigDecimal amount;
	private String status;
	private String reason;
	private Instant createdAt;
	private Instant updatedAt;
}
