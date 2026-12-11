package io.credora.core.credit.mapper;

import io.credora.core.credit.dto.CreditFacilityResponse;
import io.credora.core.credit.entity.CreditFacility;
import java.math.BigDecimal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CreditFacilityMapper {

    @Mapping(target = "userId", source = "entity.user.id")
    @Mapping(target = "financierId", source = "entity.financier.id")
    @Mapping(target = "creditApplicationId", source = "entity.creditApplication.id")
    CreditFacilityResponse toResponse(CreditFacility entity,
            BigDecimal spentAmount, BigDecimal totalInstallmentAmount, BigDecimal totalRepaidAmount, BigDecimal outstandingDebt, BigDecimal overdueDebt);
}
