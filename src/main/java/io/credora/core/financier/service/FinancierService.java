package io.credora.core.financier.service;

import io.credora.core.financier.dto.FinancierResponse;
import io.credora.core.financier.entity.FinancierStatus;
import io.credora.core.financier.mapper.FinancierMapper;
import io.credora.core.financier.repository.FinancierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FinancierService {

    private final FinancierRepository repository;
    private final FinancierMapper mapper;

    public Page<FinancierResponse> list(FinancierStatus status, Pageable pageable) {
        return repository.list(status, pageable).map(mapper::toResponse);
    }
}
