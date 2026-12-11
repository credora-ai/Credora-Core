package io.credora.core.user.service;

import io.credora.core.common.exception.InvalidSearchCriteriaException;
import io.credora.core.common.exception.ResourceNotFoundException;
import io.credora.core.user.dto.UserResponse;
import io.credora.core.user.dto.UserSearch;
import io.credora.core.user.mapper.UserMapper;
import io.credora.core.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository repository;
    private final UserMapper mapper;

    public UserResponse get(long id) {
        return repository.findById(id).map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Customer does not exist."));
    }

    public void requireExists(long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Customer does not exist.");
        }
    }

    public Page<UserResponse> search(UserSearch criteria, Pageable pageable) {
        if (!criteria.hasIdentifier()) {
            throw new InvalidSearchCriteriaException("Provide at least one customer identifier.");
        }
        return repository.search(criteria.userId(), criteria.nationalId(), criteria.username(), criteria.mobile(), pageable)
                .map(mapper::toResponse);
    }
}
