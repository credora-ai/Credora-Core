package io.credora.core.purchase.service;

import io.credora.core.common.exception.ResourceNotFoundException;
import io.credora.core.purchase.dto.PurchaseResponse;
import io.credora.core.purchase.entity.PurchaseStatus;
import io.credora.core.purchase.mapper.PurchaseMapper;
import io.credora.core.purchase.repository.PurchaseRepository;
import io.credora.core.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PurchaseService {

    private final PurchaseRepository repository;
    private final PurchaseMapper mapper;
    private final UserService users;

    public PurchaseResponse get(long id) {
        return repository.findById(id).map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase does not exist."));
    }

    public Page<PurchaseResponse> history(long userId, PurchaseStatus status, Long merchantId, Pageable pageable) {
        users.requireExists(userId);
        return repository.history(userId, status, merchantId, pageable).map(mapper::toResponse);
    }
}
