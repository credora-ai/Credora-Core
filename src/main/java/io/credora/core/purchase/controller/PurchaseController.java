package io.credora.core.purchase.controller;

import io.credora.core.common.validation.PageQuery;
import io.credora.core.common.validation.PageResponse;
import io.credora.core.purchase.dto.PurchaseResponse;
import io.credora.core.purchase.entity.PurchaseStatus;
import io.credora.core.purchase.service.PurchaseService;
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
public class PurchaseController {

    private final PurchaseService service;

    @PreAuthorize("hasAuthority('SCOPE_purchase:read') and "
            + "(hasAuthority('SCOPE_customer:inspect') or @ownership.user(principal, #id))")
    @GetMapping("/users/{id}/purchases")
    @Operation(operationId = "listUserPurchases", description = "List a customer’s purchase records across all credit facilities. Sort fields are createdAt, purchasedAt, amount, status, id. Defaults to createdAt desc.")
    @ApiResponse(responseCode = "200", description = "Successful lookup", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Requested resource does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected internal error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<PurchaseResponse> listUserPurchases(@PathVariable @Positive @Parameter(example = "1") long id,
            @RequestParam(required = false) PurchaseStatus status,
            @RequestParam(required = false) @Positive Long merchantId,
            @Valid @ParameterObject @ModelAttribute PageQuery page) {
        var pageable = page.toPageable(Sort.by(Sort.Direction.DESC, "createdAt"),
                "createdAt", "purchasedAt", "amount", "status", "id");
        return PageResponse.from(service.history(id, status, merchantId, pageable));
    }

    @PreAuthorize("hasAuthority('SCOPE_purchase:read') and "
            + "(hasAuthority('SCOPE_customer:inspect') or @ownership.purchase(principal, #id))")
    @GetMapping("/purchases/{id}")
    @Operation(operationId = "getPurchase", description = "Get a purchase record and its merchant, credit facility, amount and status.")
    @ApiResponse(responseCode = "200", description = "Successful lookup", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Requested resource does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected internal error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public PurchaseResponse getPurchase(@PathVariable @Positive @Parameter(example = "11") long id) {
        return service.get(id);
    }
}
