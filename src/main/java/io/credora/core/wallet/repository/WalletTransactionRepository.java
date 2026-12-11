package io.credora.core.wallet.repository;

import io.credora.core.wallet.entity.WalletTransaction;
import io.credora.core.wallet.entity.WalletTransactionStatus;
import io.credora.core.wallet.entity.WalletTransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface WalletTransactionRepository extends Repository<WalletTransaction, Long> {

    @EntityGraph(attributePaths = {"wallet", "payment"})
    @Query("""
            select t from WalletTransaction t
            where t.wallet.id = :walletId and (:type is null or t.type = :type)
              and (:status is null or t.status = :status)
            """)
    Page<WalletTransaction> history(Long walletId, WalletTransactionType type, WalletTransactionStatus status,
            Pageable pageable);
}
