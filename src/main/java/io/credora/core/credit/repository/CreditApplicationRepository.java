package io.credora.core.credit.repository;

import io.credora.core.credit.entity.CreditApplication;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;

public interface CreditApplicationRepository extends Repository<CreditApplication, Long> {

    @EntityGraph(attributePaths = {"user", "financier"})
    Optional<CreditApplication> findById(Long id);
}
