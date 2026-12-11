package io.credora.core.credit.repository;

import io.credora.core.credit.entity.CreditFacility;
import io.credora.core.credit.entity.CreditFacilityStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface CreditFacilityRepository extends Repository<CreditFacility, Long> {

    @EntityGraph(attributePaths = {"user", "financier", "creditApplication"})
    Optional<CreditFacility> findById(Long id);

    boolean existsById(Long id);

    @EntityGraph(attributePaths = {"user", "financier", "creditApplication"})
    @Query("""
            select c from CreditFacility c
            where c.user.id = :userId and (:status is null or c.status = :status)
            """)
    Page<CreditFacility> findForUser(Long userId, CreditFacilityStatus status, Pageable pageable);
}
