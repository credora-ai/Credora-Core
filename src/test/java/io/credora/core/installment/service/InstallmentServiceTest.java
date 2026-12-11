package io.credora.core.installment.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import io.credora.core.credit.service.CreditFacilityService;
import io.credora.core.installment.entity.Installment;
import io.credora.core.installment.entity.InstallmentStatus;
import io.credora.core.installment.mapper.InstallmentMapper;
import io.credora.core.installment.repository.InstallmentRepository;
import io.credora.core.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InstallmentServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 11);
    private final InstallmentRepository repository = mock(InstallmentRepository.class);
    private final InstallmentService service = new InstallmentService(repository,
            Mappers.getMapper(InstallmentMapper.class), mock(UserService.class), mock(CreditFacilityService.class),
            Clock.fixed(Instant.parse("2026-12-11T00:00:00Z"), ZoneOffset.UTC));

    @Test
    void calculatesRemainingAmountAndOnlyMarksPastOutstandingItemsOverdue() {
        var beforeToday = installment(1L, TODAY.minusDays(1), "25.75", InstallmentStatus.PARTIALLY_PAID);
        var dueToday = installment(2L, TODAY, "0.00", InstallmentStatus.UNPAID);
        var paidInFull = installment(3L, TODAY.minusDays(1), "100.00", InstallmentStatus.PAID);
        var pageable = PageRequest.ofSize(20);
        when(repository.schedule(1L, null, pageable)).thenReturn(new PageImpl<>(List.of(beforeToday, dueToday, paidInFull)));

        var result = service.schedule(1L, null, pageable).getContent();

        assertThat(result.get(0).remainingAmount()).isEqualByComparingTo("74.25");
        assertThat(result.get(0).overdue()).isTrue();
        assertThat(result.get(1).overdue()).isFalse();
        assertThat(result.get(2).remainingAmount()).isEqualByComparingTo("0.00");
        assertThat(result.get(2).overdue()).isFalse();
    }

    @Test
    void returnsAnInstallmentDueTodayAsUpcoming() {
        var dueToday = installment(3L, TODAY, "25.75", InstallmentStatus.PARTIALLY_PAID);
        when(repository.upcoming(1L, TODAY, PageRequest.ofSize(1))).thenReturn(List.of(dueToday));

        var result = service.next(1L);

        assertThat(result).hasValueSatisfying(item -> {
            assertThat(item.id()).isEqualTo(3L);
            assertThat(item.status()).isEqualTo(InstallmentStatus.PARTIALLY_PAID);
            assertThat(item.overdue()).isFalse();
        });
    }

    private Installment installment(long id, LocalDate dueDate, String paid, InstallmentStatus status) {
        Installment installment = mock(Installment.class);
        when(installment.getId()).thenReturn(id);
        when(installment.getAmount()).thenReturn(new BigDecimal("100.00"));
        when(installment.getPaidAmount()).thenReturn(new BigDecimal(paid));
        when(installment.getDueDate()).thenReturn(dueDate);
        when(installment.getStatus()).thenReturn(status);
        return installment;
    }
}
