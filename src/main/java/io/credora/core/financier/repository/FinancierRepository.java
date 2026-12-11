package io.credora.core.financier.repository;

import io.credora.core.financier.entity.Financier;
import io.credora.core.financier.entity.FinancierStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface FinancierRepository extends Repository<Financier, Long> {

    @Query("select f from Financier f where :status is null or f.status = :status")
    Page<Financier> list(FinancierStatus status, Pageable pageable);
}
