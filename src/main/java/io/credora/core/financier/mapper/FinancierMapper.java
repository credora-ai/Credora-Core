package io.credora.core.financier.mapper;

import io.credora.core.financier.dto.FinancierResponse;
import io.credora.core.financier.entity.Financier;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface FinancierMapper {

    FinancierResponse toResponse(Financier entity);
}
