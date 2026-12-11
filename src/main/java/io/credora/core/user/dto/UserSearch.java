package io.credora.core.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UserSearch(
        @Positive @Schema(example = "1") Long userId,
        @Size(max = 32) @Pattern(regexp = NON_BLANK_PATTERN) @Schema(example = "SIM-0001") String nationalId,
        @Size(max = 64) @Pattern(regexp = NON_BLANK_PATTERN) @Schema(example = "customer01") String username,
        @Size(max = 32) @Pattern(regexp = NON_BLANK_PATTERN) @Schema(example = "+46760677633") String mobile) {

    private static final String NON_BLANK_PATTERN = "[\\s\\S]*\\S[\\s\\S]*";

    public boolean hasIdentifier() {
        return userId != null || nationalId != null || username != null || mobile != null;
    }
}
