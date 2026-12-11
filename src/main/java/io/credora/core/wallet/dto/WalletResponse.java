package io.credora.core.wallet.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record WalletResponse(
        Long id,
        Long userId,
        BigDecimal balance,
        Instant createdAt,
        Instant updatedAt) {
}
