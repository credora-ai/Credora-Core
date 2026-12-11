package io.credora.core.installment.mapper;

import io.credora.core.installment.dto.InstallmentResponse;
import io.credora.core.installment.entity.Installment;
import java.math.BigDecimal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface InstallmentMapper {

    @Mapping(target = "creditFacilityId", source = "entity.creditFacility.id")
    InstallmentResponse toResponse(Installment entity,
            BigDecimal remainingAmount, boolean overdue);
}
