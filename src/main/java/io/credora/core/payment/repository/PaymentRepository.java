package io.credora.core.payment.repository;

import io.credora.core.payment.entity.Payment;
import io.credora.core.payment.entity.PaymentMethod;
import io.credora.core.payment.entity.PaymentStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface PaymentRepository extends Repository<Payment, Long> {

    @EntityGraph(attributePaths = {"installment"})
    Optional<Payment> findById(Long id);

    @EntityGraph(attributePaths = "installment")
    @Query("""
            select p from Payment p
            where p.installment.creditFacility.user.id = :userId
              and (:status is null or p.status = :status) and (:method is null or p.method = :method)
            """)
    Page<Payment> history(Long userId, PaymentStatus status, PaymentMethod method, Pageable pageable);
}
