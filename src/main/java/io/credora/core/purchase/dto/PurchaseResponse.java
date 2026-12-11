package io.credora.core.purchase.dto;

import io.credora.core.purchase.entity.PurchaseStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;

public record PurchaseResponse(
        Long id,
        Long creditFacilityId,
        Long merchantId,
        BigDecimal amount,
        String referenceNumber,
        PurchaseStatus status,
        @Schema(types = {"string", "null"}, format = "date-time") Instant purchasedAt,
        Instant createdAt,
        Instant updatedAt) {
}
