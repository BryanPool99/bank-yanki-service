package com.bank.yanki.infrastructure.persistence.mongo;

import com.bank.yanki.domain.DocumentType;
import com.bank.yanki.domain.WalletStatus;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "wallets")
public class WalletDocument {

	@Id
	private String id;
	private DocumentType documentType;
	private String documentNumber;
	@Indexed(unique = true)
	private String phone;
	private String imei;
	private String email;
	private BigDecimal balance;
	private String debitCardId;
	private String primaryAccountId;
	private WalletStatus status;
}
