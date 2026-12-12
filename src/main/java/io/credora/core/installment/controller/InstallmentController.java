package io.credora.core.installment.controller;

import io.credora.core.common.validation.PageQuery;
import io.credora.core.common.validation.PageResponse;
import io.credora.core.installment.dto.InstallmentResponse;
import io.credora.core.installment.entity.InstallmentStatus;
import io.credora.core.installment.service.InstallmentService;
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
import org.springframework.http.ResponseEntity;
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
public class InstallmentController {

    private final InstallmentService service;

    @PreAuthorize("hasAuthority('SCOPE_installment:read') and "
            + "(hasAuthority('SCOPE_customer:inspect') or @ownership.credit(principal, #id))")
    @GetMapping("/credits/{id}/installments")
    @Operation(operationId = "listCreditInstallments", description = "List a facility’s installment schedule and each installment’s remaining amount and live overdue flag. Sort fields are installmentNumber, dueDate, amount, paidAmount, status, id. Defaults to installmentNumber asc.")
    @ApiResponse(responseCode = "200", description = "Successful lookup", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Requested resource does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected internal error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<InstallmentResponse> listCreditInstallments(@PathVariable @Positive @Parameter(example = "1") long id,
            @RequestParam(required = false) InstallmentStatus status,
            @Valid @ParameterObject @ModelAttribute PageQuery page) {
        var pageable = page.toPageable(Sort.by(Sort.Direction.ASC, "installmentNumber"),
                "installmentNumber", "dueDate", "amount", "paidAmount", "status", "id");
        return PageResponse.from(service.schedule(id, status, pageable));
    }

    @PreAuthorize("hasAuthority('SCOPE_installment:read') and "
            + "(hasAuthority('SCOPE_customer:inspect') or @ownership.user(principal, #id))")
    @GetMapping("/users/{id}/installments/overdue")
    @Operation(operationId = "listOverdueInstallments", description = "List installments with a positive balance and due dates before today in UTC. Sort fields are dueDate, amount, paidAmount, status, id. Defaults to dueDate asc.")
    @ApiResponse(responseCode = "200", description = "Successful lookup", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Requested resource does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected internal error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<InstallmentResponse> listOverdueInstallments(@PathVariable @Positive @Parameter(example = "1") long id,
            @RequestParam(required = false) InstallmentStatus status,
            @Valid @ParameterObject @ModelAttribute PageQuery page) {
        var pageable = page.toPageable(Sort.by(Sort.Direction.ASC, "dueDate"),
                "dueDate", "amount", "paidAmount", "status", "id");
        return PageResponse.from(service.overdue(id, status, pageable));
    }

    @PreAuthorize("hasAuthority('SCOPE_installment:read') and "
            + "(hasAuthority('SCOPE_customer:inspect') or @ownership.user(principal, #id))")
    @GetMapping("/users/{id}/installments/next")
    @Operation(operationId = "getNextInstallment", description = "Get the earliest installment with a positive remaining amount due today or later in UTC. A tie is resolved by installment ID.")
    @ApiResponse(responseCode = "200", description = "Successful lookup", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "204", description = "Existing customer has no upcoming unpaid installment", content = @Content)
    @ApiResponse(responseCode = "400", description = "Invalid request parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Requested resource does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected internal error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<InstallmentResponse> getNextInstallment(@PathVariable @Positive @Parameter(example = "1") long id) {
        return service.next(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }
}
