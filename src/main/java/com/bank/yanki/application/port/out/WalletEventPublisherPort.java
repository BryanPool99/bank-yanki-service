package com.bank.yanki.application.port.out;

import com.bank.yanki.domain.WalletTransfer;

public interface WalletEventPublisherPort {

	void publishTransfer(WalletTransfer transfer);
}
