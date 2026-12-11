package io.credora.core.purchase.repository;

import io.credora.core.purchase.entity.Purchase;
import io.credora.core.purchase.entity.PurchaseStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface PurchaseRepository extends Repository<Purchase, Long> {

    @EntityGraph(attributePaths = {"creditFacility", "merchant"})
    Optional<Purchase> findById(Long id);

    @EntityGraph(attributePaths = {"creditFacility", "merchant"})
    @Query("""
            select p from Purchase p where p.creditFacility.user.id = :userId
              and (:status is null or p.status = :status)
              and (:merchantId is null or p.merchant.id = :merchantId)
            """)
    Page<Purchase> history(Long userId, PurchaseStatus status, Long merchantId, Pageable pageable);
}
