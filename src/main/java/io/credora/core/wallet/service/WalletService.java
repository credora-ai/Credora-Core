package io.credora.core.wallet.service;

import io.credora.core.common.exception.ResourceNotFoundException;
import io.credora.core.user.service.UserService;
import io.credora.core.wallet.dto.WalletResponse;
import io.credora.core.wallet.dto.WalletTransactionResponse;
import io.credora.core.wallet.entity.WalletTransactionStatus;
import io.credora.core.wallet.entity.WalletTransactionType;
import io.credora.core.wallet.mapper.WalletMapper;
import io.credora.core.wallet.mapper.WalletTransactionMapper;
import io.credora.core.wallet.repository.WalletRepository;
import io.credora.core.wallet.repository.WalletTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WalletService {

    private final WalletRepository repository;
    private final WalletMapper mapper;
    private final UserService users;
    private final WalletTransactionRepository transactions;
    private final WalletTransactionMapper transactionMapper;

    public WalletResponse get(long userId) {
        return repository.findByUserId(userId).map(mapper::toResponse).orElseThrow(() -> {
            users.requireExists(userId);
            return new ResourceNotFoundException("Cash wallet does not exist.");
        });
    }

    public Page<WalletTransactionResponse> history(long userId, WalletTransactionType type,
            WalletTransactionStatus status, Pageable pageable) {
        var wallet = repository.findByUserId(userId);
        if (wallet.isEmpty()) {
            users.requireExists(userId);
            return Page.empty(pageable);
        }
        return transactions.history(wallet.get().getId(), type, status, pageable).map(transactionMapper::toResponse);
    }
}
