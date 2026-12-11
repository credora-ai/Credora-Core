package io.credora.core.credit.service;

import io.credora.core.common.exception.ResourceNotFoundException;
import io.credora.core.credit.dto.CreditApplicationResponse;
import io.credora.core.credit.mapper.CreditApplicationMapper;
import io.credora.core.credit.repository.CreditApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CreditApplicationService {

    private final CreditApplicationRepository repository;
    private final CreditApplicationMapper mapper;

    public CreditApplicationResponse get(long id) {
        return repository.findById(id).map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Credit application does not exist."));
    }
}
