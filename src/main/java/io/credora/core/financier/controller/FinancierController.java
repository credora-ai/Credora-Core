package io.credora.core.financier.controller;

import io.credora.core.common.validation.PageQuery;
import io.credora.core.common.validation.PageResponse;
import io.credora.core.financier.dto.FinancierResponse;
import io.credora.core.financier.entity.FinancierStatus;
import io.credora.core.financier.service.FinancierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Sort;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FinancierController {

    private final FinancierService service;

    @PreAuthorize("hasAuthority('SCOPE_financier:read')")
    @GetMapping("/financiers")
    @Operation(operationId = "listFinanciers", description = "List financial providers and optionally filter by provider status. Sort fields are id, name, code, status. Defaults to id asc.")
    @ApiResponse(responseCode = "200", description = "Successful lookup", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected internal error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<FinancierResponse> listFinanciers(@RequestParam(required = false) FinancierStatus status,
            @Valid @ParameterObject @ModelAttribute PageQuery page) {
        var pageable = page.toPageable(Sort.by(Sort.Direction.ASC, "id"),
                "id", "name", "code", "status");
        return PageResponse.from(service.list(status, pageable));
    }
}
