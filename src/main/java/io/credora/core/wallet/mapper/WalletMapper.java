package io.credora.core.wallet.mapper;

import io.credora.core.wallet.dto.WalletResponse;
import io.credora.core.wallet.entity.Wallet;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface WalletMapper {

    @Mapping(target = "userId", source = "user.id")
    WalletResponse toResponse(Wallet entity);
}
