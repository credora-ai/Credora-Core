package io.credora.core.financier.dto;

import io.credora.core.financier.entity.FinancierStatus;
import java.time.Instant;

public record FinancierResponse(
        Long id,
        String name,
        String code,
        FinancierStatus status,
        Instant createdAt,
        Instant updatedAt) {
}
