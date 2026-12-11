package io.credora.core.merchant.repository;

import io.credora.core.merchant.entity.Merchant;
import io.credora.core.merchant.entity.MerchantStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface MerchantRepository extends Repository<Merchant, Long> {

    Optional<Merchant> findById(Long id);

    @Query("""
            select m from Merchant m
            where (:name is null or lower(m.name) like :name escape '!')
              and (:category is null or lower(m.category) = :category)
              and (:status is null or m.status = :status)
            """)
    Page<Merchant> search(String name, String category, MerchantStatus status, Pageable pageable);
}
