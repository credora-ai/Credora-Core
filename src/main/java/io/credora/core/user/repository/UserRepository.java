package io.credora.core.user.repository;

import io.credora.core.user.entity.User;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface UserRepository extends Repository<User, Long> {

    Optional<User> findById(Long id);

    boolean existsById(Long id);

    @Query("""
            select u from User u
            where (:userId is null or u.id = :userId)
              and (:nationalId is null or u.nationalId = :nationalId)
              and (:username is null or u.username = :username)
              and (:mobile is null or u.mobile = :mobile)
            """)
    Page<User> search(Long userId, String nationalId, String username, String mobile, Pageable pageable);
}
