package io.credora.core.merchant.controller;

import io.credora.core.common.validation.PageQuery;
import io.credora.core.common.validation.PageResponse;
import io.credora.core.merchant.dto.MerchantResponse;
import io.credora.core.merchant.dto.MerchantSearch;
import io.credora.core.merchant.service.MerchantService;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class MerchantController {

    private final MerchantService service;

    @PreAuthorize("hasAuthority('SCOPE_merchant:read')")
    @GetMapping("/merchants")
    @Operation(operationId = "searchMerchants", description = "Search merchants by literal name substring, exact category or status. Text matching is case-insensitive. Sort fields are id, name, category, status, code. Defaults to id asc.")
    @ApiResponse(responseCode = "200", description = "Successful lookup", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected internal error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<MerchantResponse> searchMerchants(@Valid @ParameterObject @ModelAttribute MerchantSearch criteria,
            @Valid @ParameterObject @ModelAttribute PageQuery page) {
        var pageable = page.toPageable(Sort.by(Sort.Direction.ASC, "id"),
                "id", "name", "category", "status", "code");
        return PageResponse.from(service.search(criteria, pageable));
    }

    @PreAuthorize("hasAuthority('SCOPE_merchant:read')")
    @GetMapping("/merchants/{id}")
    @Operation(operationId = "getMerchant", description = "Get a merchant’s name, category, address and contract status.")
    @ApiResponse(responseCode = "200", description = "Successful lookup", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Requested resource does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected internal error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public MerchantResponse getMerchant(@PathVariable @Positive @Parameter(example = "1") long id) {
        return service.get(id);
    }
}
