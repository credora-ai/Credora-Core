package io.credora.core.credit.dto;

import io.credora.core.credit.entity.CreditFacilityStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record CreditFacilityResponse(
        Long id,
        Long userId,
        Long financierId,
        Long creditApplicationId,
        BigDecimal allocatedAmount,
        BigDecimal availableAmount,
        Instant activatedAt,
        CreditFacilityStatus status,
        Instant createdAt,
        Instant updatedAt,
        BigDecimal spentAmount,
        BigDecimal totalInstallmentAmount,
        BigDecimal totalRepaidAmount,
        BigDecimal outstandingDebt,
        BigDecimal overdueDebt) {
}
