package io.credora.core.wallet.repository;

import io.credora.core.wallet.entity.Wallet;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;

public interface WalletRepository extends Repository<Wallet, Long> {

    @EntityGraph(attributePaths = "user")
    Optional<Wallet> findByUserId(Long userId);
}
