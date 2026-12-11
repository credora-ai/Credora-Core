package io.credora.core.wallet.mapper;

import io.credora.core.wallet.dto.WalletTransactionResponse;
import io.credora.core.wallet.entity.WalletTransaction;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface WalletTransactionMapper {

    @Mapping(target = "walletId", source = "wallet.id")
    @Mapping(target = "paymentId", source = "payment.id")
    WalletTransactionResponse toResponse(WalletTransaction entity);
}
