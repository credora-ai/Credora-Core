package io.credora.core.payment.service;

import io.credora.core.common.exception.ResourceNotFoundException;
import io.credora.core.payment.dto.PaymentResponse;
import io.credora.core.payment.entity.PaymentMethod;
import io.credora.core.payment.entity.PaymentStatus;
import io.credora.core.payment.mapper.PaymentMapper;
import io.credora.core.payment.repository.PaymentRepository;
import io.credora.core.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentService {

    private final PaymentRepository repository;
    private final PaymentMapper mapper;
    private final UserService users;

    public PaymentResponse get(long id) {
        return repository.findById(id).map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Payment does not exist."));
    }

    public Page<PaymentResponse> history(long userId, PaymentStatus status, PaymentMethod method, Pageable pageable) {
        users.requireExists(userId);
        return repository.history(userId, status, method, pageable).map(mapper::toResponse);
    }
}
