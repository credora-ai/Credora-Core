package io.credora.core.merchant.dto;

import io.credora.core.merchant.entity.MerchantStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

public record MerchantSearch(
        @Size(max = 120) @Schema(description = "Case-insensitive literal name substring", example = "aurora") String name,
        @Size(max = 64) @Schema(description = "Case-insensitive exact category", example = "ELECTRONICS") String category,
        MerchantStatus status) {
}
