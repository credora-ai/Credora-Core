package io.credora.core.credit.mapper;

import io.credora.core.credit.dto.CreditApplicationResponse;
import io.credora.core.credit.entity.CreditApplication;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CreditApplicationMapper {

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "financierId", source = "financier.id")
    CreditApplicationResponse toResponse(CreditApplication entity);
}
