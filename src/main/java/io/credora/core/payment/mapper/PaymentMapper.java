package io.credora.core.payment.mapper;

import io.credora.core.payment.dto.PaymentResponse;
import io.credora.core.payment.entity.Payment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PaymentMapper {

    @Mapping(target = "installmentId", source = "installment.id")
    PaymentResponse toResponse(Payment entity);
}
