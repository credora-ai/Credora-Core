package io.credora.core.wallet.controller;

import io.credora.core.common.validation.PageQuery;
import io.credora.core.common.validation.PageResponse;
import io.credora.core.wallet.dto.WalletResponse;
import io.credora.core.wallet.dto.WalletTransactionResponse;
import io.credora.core.wallet.entity.WalletTransactionStatus;
import io.credora.core.wallet.entity.WalletTransactionType;
import io.credora.core.wallet.service.WalletService;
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
public class WalletController {

    private final WalletService service;

    @PreAuthorize("hasAuthority('SCOPE_wallet:read') and "
            + "(hasAuthority('SCOPE_customer:inspect') or @ownership.user(principal, #id))")
    @GetMapping("/users/{id}/wallet")
    @Operation(operationId = "getUserWallet", description = "Get the cash wallet balance for a customer.")
    @ApiResponse(responseCode = "200", description = "Successful lookup", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Requested resource does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected internal error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public WalletResponse getUserWallet(@PathVariable @Positive @Parameter(example = "1") long id) {
        return service.get(id);
    }

    @PreAuthorize("hasAuthority('SCOPE_wallet-transaction:read') and "
            + "(hasAuthority('SCOPE_customer:inspect') or @ownership.user(principal, #id))")
    @GetMapping("/users/{id}/wallet/transactions")
    @Operation(operationId = "listWalletTransactions", description = "List all wallet activity by default, including failed and pending transactions. Sort fields are createdAt, amount, type, status, id. Defaults to createdAt desc.")
    @ApiResponse(responseCode = "200", description = "Successful lookup", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Requested resource does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected internal error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<WalletTransactionResponse> listWalletTransactions(@PathVariable @Positive @Parameter(example = "1") long id,
            @RequestParam(required = false) WalletTransactionType type,
            @RequestParam(required = false) WalletTransactionStatus status,
            @Valid @ParameterObject @ModelAttribute PageQuery page) {
        var pageable = page.toPageable(Sort.by(Sort.Direction.DESC, "createdAt"),
                "createdAt", "amount", "type", "status", "id");
        return PageResponse.from(service.history(id, type, status, pageable));
    }
}
