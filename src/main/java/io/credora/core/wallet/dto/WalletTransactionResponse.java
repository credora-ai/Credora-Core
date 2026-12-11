package io.credora.core.wallet.dto;

import io.credora.core.wallet.entity.WalletTransactionStatus;
import io.credora.core.wallet.entity.WalletTransactionType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;

public record WalletTransactionResponse(
        Long id,
        Long walletId,
        BigDecimal amount,
        WalletTransactionType type,
        WalletTransactionStatus status,
        String referenceId,
        String description,
        @Schema(types = {"integer", "null"}, format = "int64") Long paymentId,
        Instant createdAt,
        Instant updatedAt) {
}
