package com.gsp.wallet_service.dto;

import com.gsp.wallet_service.enums.TransactionStatus;
import com.gsp.wallet_service.enums.WalletTransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record WalletTransactionResponse(
        Long id,
        Long fromWalletId,
        Long toWalletId,
        BigDecimal amount,
        WalletTransactionType type,
        TransactionStatus status,
        LocalDateTime createdAt
) {

}
