package io.credora.core.credit.dto;

import io.credora.core.credit.entity.CreditApplicationStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;

public record CreditApplicationResponse(
        Long id,
        Long userId,
        Long financierId,
        BigDecimal requestedAmount,
        Integer installmentCount,
        CreditApplicationStatus status,
        @Schema(types = {"string", "null"}) String rejectionReason,
        Instant createdAt,
        Instant updatedAt) {
}
