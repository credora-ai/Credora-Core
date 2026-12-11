package io.credora.core.merchant.mapper;

import io.credora.core.merchant.dto.MerchantResponse;
import io.credora.core.merchant.entity.Merchant;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MerchantMapper {

    MerchantResponse toResponse(Merchant entity);
}
