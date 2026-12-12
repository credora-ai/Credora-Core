package io.credora.core.credit.controller;

import io.credora.core.credit.dto.CreditApplicationResponse;
import io.credora.core.credit.service.CreditApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CreditApplicationController {

    private final CreditApplicationService service;

    @PreAuthorize("hasAuthority('SCOPE_credit-application:read') and "
            + "(hasAuthority('SCOPE_customer:inspect') or @ownership.application(principal, #id))")
    @GetMapping("/credit-applications/{id}")
    @Operation(operationId = "getCreditApplication", description = "Get the application decision and rejection reason when applicable.")
    @ApiResponse(responseCode = "200", description = "Successful lookup", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Requested resource does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected internal error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public CreditApplicationResponse getCreditApplication(@PathVariable @Positive @Parameter(example = "61") long id) {
        return service.get(id);
    }
}
