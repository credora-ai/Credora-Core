package io.credora.core.credit.controller;

import io.credora.core.common.validation.PageQuery;
import io.credora.core.common.validation.PageResponse;
import io.credora.core.credit.dto.CreditFacilityResponse;
import io.credora.core.credit.entity.CreditFacilityStatus;
import io.credora.core.credit.service.CreditFacilityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Sort;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CreditFacilityController {

    private final CreditFacilityService service;

    @PreAuthorize("hasAuthority('SCOPE_credit-facility:read') and "
            + "(hasAuthority('SCOPE_customer:inspect') or @ownership.user(principal, #id))")
    @GetMapping("/users/{id}/credits")
    @Operation(operationId = "listUserCredits", description = "List credit facilities for an existing customer with purchase credit and installment debt totals. Sort fields are id, activatedAt, allocatedAmount, availableAmount, status. Defaults to id asc.")
    @ApiResponse(responseCode = "200", description = "Successful lookup", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Requested resource does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected internal error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<CreditFacilityResponse> listUserCredits(@PathVariable @Positive @Parameter(example = "1") long id,
            @RequestParam(required = false) CreditFacilityStatus status,
            @Valid @ParameterObject @ModelAttribute PageQuery page) {
        var pageable = page.toPageable(Sort.by(Sort.Direction.ASC, "id"),
                "id", "activatedAt", "allocatedAmount", "availableAmount", "status");
        return PageResponse.from(service.list(id, status, pageable));
    }

    @PreAuthorize("hasAuthority('SCOPE_credit-facility:read') and "
            + "(hasAuthority('SCOPE_customer:inspect') or @ownership.credit(principal, #id))")
    @GetMapping("/credits/{id}")
    @Operation(operationId = "getCreditFacility", description = "Get a facility and its allocated, available and spent credit, principal, repaid amount, outstanding debt and overdue debt.")
    @ApiResponse(responseCode = "200", description = "Successful lookup", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Requested resource does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected internal error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public CreditFacilityResponse getCreditFacility(@PathVariable @Positive @Parameter(example = "1") long id) {
        return service.get(id);
    }
}
