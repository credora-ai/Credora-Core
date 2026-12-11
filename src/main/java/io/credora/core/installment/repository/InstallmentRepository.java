package io.credora.core.installment.repository;

import io.credora.core.installment.entity.Installment;
import io.credora.core.installment.entity.InstallmentStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface InstallmentRepository extends Repository<Installment, Long> {

    @EntityGraph(attributePaths = "creditFacility")
    @Query("""
            select i from Installment i
            where i.creditFacility.id = :facilityId and (:status is null or i.status = :status)
            """)
    Page<Installment> schedule(Long facilityId, InstallmentStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "creditFacility")
    @Query("""
            select i from Installment i
            where i.creditFacility.user.id = :userId and i.dueDate < :today
              and i.paidAmount < i.amount and (:status is null or i.status = :status)
            """)
    Page<Installment> overdue(Long userId, LocalDate today, InstallmentStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "creditFacility")
    @Query("""
            select i from Installment i
            where i.creditFacility.user.id = :userId and i.dueDate >= :today and i.paidAmount < i.amount
            order by i.dueDate, i.id
            """)
    List<Installment> upcoming(Long userId, LocalDate today, Pageable pageable);

    @Query("""
            select i.creditFacility.id as facilityId, sum(i.amount) as totalAmount,
                   sum(i.paidAmount) as repaidAmount,
                   sum(case when i.dueDate < :today then i.amount - i.paidAmount else 0 end) as overdueAmount
            from Installment i where i.creditFacility.id in :facilityIds
            group by i.creditFacility.id
            """)
    List<DebtTotals> summarize(Collection<Long> facilityIds, LocalDate today);

    interface DebtTotals {
        Long getFacilityId();
        BigDecimal getTotalAmount();
        BigDecimal getRepaidAmount();
        BigDecimal getOverdueAmount();
    }
}
