package io.credora.core.merchant.dto;

import io.credora.core.merchant.entity.MerchantStatus;
import java.time.Instant;

public record MerchantResponse(
        Long id,
        String name,
        String code,
        String category,
        String address,
        MerchantStatus status,
        Instant createdAt,
        Instant updatedAt) {
}
