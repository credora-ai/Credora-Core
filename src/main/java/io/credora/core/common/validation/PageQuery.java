package io.credora.core.common.validation;

import java.util.List;

import io.credora.core.common.exception.InvalidRequestException;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public record PageQuery(
        @Schema(description = "Zero-based page number", defaultValue = "0") @Min(0) Integer page,
        @Schema(description = "Page size, from 1 to 100", defaultValue = "20") @Min(1) @Max(100) Integer size,
        @Schema(description = "One allowed field and optional direction, asc or desc", example = "id,desc")
        @Size(max = 60) String sort) {

    public Pageable toPageable(Sort defaultSort, String... allowedFields) {
        int pageNumber = page == null ? 0 : page;
        int pageSize = size == null ? 20 : size;
        if ((long) pageNumber * pageSize > Integer.MAX_VALUE) {
            throw new InvalidRequestException("The requested page offset is too large.");
        }
        Sort order = defaultSort;
        if (sort != null) {
            String[] parts = sort.split(",", -1);
            if (parts.length > 2 || !List.of(allowedFields).contains(parts[0])) {
                throw new InvalidRequestException("Unsupported sort field.");
            }
            Sort.Direction direction = parts.length == 1 ? Sort.Direction.ASC
                    : Sort.Direction.fromOptionalString(parts[1])
                            .orElseThrow(() -> new InvalidRequestException("Unsupported sort direction."));
            order = Sort.by(direction, parts[0]);
        }
        if (order.getOrderFor("id") == null) {
            order = order.and(Sort.by("id"));
        }
        return PageRequest.of(pageNumber, pageSize, order);
    }
}
