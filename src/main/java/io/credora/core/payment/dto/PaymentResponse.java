package io.credora.core.payment.dto;

import io.credora.core.payment.entity.PaymentMethod;
import io.credora.core.payment.entity.PaymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        Long id,
        Long installmentId,
        BigDecimal amount,
        PaymentMethod method,
        PaymentStatus status,
        String referenceNumber,
        @Schema(types = {"string", "null"}) String failureReason,
        @Schema(types = {"string", "null"}, format = "date-time") Instant paidAt,
        Instant createdAt,
        Instant updatedAt) {
}
