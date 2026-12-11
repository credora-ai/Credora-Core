package io.credora.core.installment.service;

import io.credora.core.credit.service.CreditFacilityService;
import io.credora.core.installment.dto.InstallmentResponse;
import io.credora.core.installment.entity.Installment;
import io.credora.core.installment.entity.InstallmentStatus;
import io.credora.core.installment.mapper.InstallmentMapper;
import io.credora.core.installment.repository.InstallmentRepository;
import io.credora.core.user.service.UserService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InstallmentService {

    private final InstallmentRepository repository;
    private final InstallmentMapper mapper;
    private final UserService users;
    private final CreditFacilityService facilities;
    private final Clock clock;

    public Page<InstallmentResponse> schedule(long facilityId, InstallmentStatus status, Pageable pageable) {
        facilities.requireExists(facilityId);
        LocalDate today = LocalDate.now(clock);
        return repository.schedule(facilityId, status, pageable).map(item -> toResponse(item, today));
    }

    public Page<InstallmentResponse> overdue(long userId, InstallmentStatus status, Pageable pageable) {
        users.requireExists(userId);
        LocalDate today = LocalDate.now(clock);
        return repository.overdue(userId, today, status, pageable).map(item -> toResponse(item, today));
    }

    public Optional<InstallmentResponse> next(long userId) {
        users.requireExists(userId);
        LocalDate today = LocalDate.now(clock);
        return repository.upcoming(userId, today, PageRequest.ofSize(1)).stream()
                .findFirst().map(item -> toResponse(item, today));
    }

    private InstallmentResponse toResponse(Installment item, LocalDate today) {
        BigDecimal remaining = item.getAmount().subtract(item.getPaidAmount());
        boolean overdue = remaining.signum() > 0 && item.getDueDate().isBefore(today);
        return mapper.toResponse(item, remaining, overdue);
    }
}
