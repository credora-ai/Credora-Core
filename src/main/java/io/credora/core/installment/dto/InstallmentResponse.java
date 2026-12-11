package io.credora.core.installment.dto;

import io.credora.core.installment.entity.InstallmentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record InstallmentResponse(
        Long id,
        Long creditFacilityId,
        Integer installmentNumber,
        BigDecimal amount,
        BigDecimal paidAmount,
        LocalDate dueDate,
        InstallmentStatus status,
        Instant createdAt,
        Instant updatedAt,
        BigDecimal remainingAmount,
        boolean overdue) {
}
