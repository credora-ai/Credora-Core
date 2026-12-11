package io.credora.core.credit.service;

import io.credora.core.common.exception.ResourceNotFoundException;
import io.credora.core.credit.dto.CreditFacilityResponse;
import io.credora.core.credit.entity.CreditFacility;
import io.credora.core.credit.entity.CreditFacilityStatus;
import io.credora.core.credit.mapper.CreditFacilityMapper;
import io.credora.core.credit.repository.CreditFacilityRepository;
import io.credora.core.installment.repository.InstallmentRepository;
import io.credora.core.installment.repository.InstallmentRepository.DebtTotals;
import io.credora.core.user.service.UserService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CreditFacilityService {

    private final CreditFacilityRepository repository;
    private final CreditFacilityMapper mapper;
    private final UserService users;
    private final InstallmentRepository installments;
    private final Clock clock;

    public CreditFacilityResponse get(long id) {
        CreditFacility facility = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Credit facility does not exist."));
        var totals = installments.summarize(List.of(id), LocalDate.now(clock));
        return toResponse(facility, totals.stream().findFirst().orElse(null));
    }

    public void requireExists(long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Credit facility does not exist.");
        }
    }

    public Page<CreditFacilityResponse> list(long userId, CreditFacilityStatus status, Pageable pageable) {
        users.requireExists(userId);
        Page<CreditFacility> facilities = repository.findForUser(userId, status, pageable);
        if (!facilities.hasContent()) {
            return facilities.map(facility -> toResponse(facility, null));
        }
        List<Long> ids = facilities.stream().map(CreditFacility::getId).toList();
        var totals = installments.summarize(ids, LocalDate.now(clock)).stream()
                .collect(Collectors.toMap(DebtTotals::getFacilityId, Function.identity()));
        return facilities.map(facility -> toResponse(facility, totals.get(facility.getId())));
    }

    private CreditFacilityResponse toResponse(CreditFacility facility, DebtTotals totals) {
        BigDecimal spent = facility.getAllocatedAmount().subtract(facility.getAvailableAmount());
        BigDecimal total = totals == null ? BigDecimal.ZERO : totals.getTotalAmount();
        BigDecimal repaid = totals == null ? BigDecimal.ZERO : totals.getRepaidAmount();
        BigDecimal overdue = totals == null ? BigDecimal.ZERO : totals.getOverdueAmount();
        return mapper.toResponse(facility, spent, total, repaid, total.subtract(repaid), overdue);
    }
}
