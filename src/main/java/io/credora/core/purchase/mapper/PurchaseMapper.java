package io.credora.core.purchase.mapper;

import io.credora.core.purchase.dto.PurchaseResponse;
import io.credora.core.purchase.entity.Purchase;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PurchaseMapper {

    @Mapping(target = "creditFacilityId", source = "creditFacility.id")
    @Mapping(target = "merchantId", source = "merchant.id")
    PurchaseResponse toResponse(Purchase entity);
}
