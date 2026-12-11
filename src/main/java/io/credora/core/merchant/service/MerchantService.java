package io.credora.core.merchant.service;

import io.credora.core.common.exception.ResourceNotFoundException;
import io.credora.core.merchant.dto.MerchantResponse;
import io.credora.core.merchant.dto.MerchantSearch;
import io.credora.core.merchant.mapper.MerchantMapper;
import io.credora.core.merchant.repository.MerchantRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MerchantService {

    private final MerchantRepository repository;
    private final MerchantMapper mapper;

    public MerchantResponse get(long id) {
        return repository.findById(id).map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Merchant does not exist."));
    }

    public Page<MerchantResponse> search(MerchantSearch criteria, Pageable pageable) {
        String name = normalize(criteria.name());
        String category = normalize(criteria.category());
        String pattern = name == null ? null : "%" + name.replace("!", "!!")
                .replace("%", "!%").replace("_", "!_") + "%";
        return repository.search(pattern, category, criteria.status(), pageable).map(mapper::toResponse);
    }

    private String normalize(String text) {
        return text == null || text.isBlank() ? null : text.strip().toLowerCase(Locale.ROOT);
    }
}
