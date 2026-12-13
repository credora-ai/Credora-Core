package io.credora.core.auth.repository;

import java.util.List;

import io.credora.core.config.JwtProperties;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class LoginRepository implements UserDetailsService {

    private final JdbcClient jdbc;

    @Override
    @Transactional(readOnly = true)
    public LoginUser loadUserByUsername(String username) {
        var account = jdbc.sql("""
                SELECT u.id, u.username, u.status, c.password_hash
                FROM users u JOIN user_credential c ON c.user_id = u.id
                WHERE u.username = ?
                """).param(username).query(Account.class).optional()
                .orElseThrow(() -> new UsernameNotFoundException("Unknown username"));

        var roles = jdbc.sql("""
                SELECT r.code FROM user_role ur JOIN role r ON r.id = ur.role_id
                WHERE ur.user_id = ? ORDER BY r.code
                """).param(account.id()).query(String.class).list();
        var permissions = jdbc.sql("""
                SELECT DISTINCT p.code FROM user_role ur
                JOIN role_permission rp ON rp.role_id = ur.role_id
                JOIN permission p ON p.id = rp.permission_id
                WHERE ur.user_id = ? -- AND p.audience = ?
                ORDER BY p.code
                """)
                .param(account.id())
                // .param(JwtProperties.CORE_AUDIENCE)
                .query(String.class).list();
        return new LoginUser(account, roles, permissions);
    }

    private record Account(long id, String username, String status, String passwordHash) {}

    @Getter
    public static final class LoginUser extends User {

        private final long userId;
        private final List<String> roles;
        private final List<String> permissions;

        private LoginUser(Account account, List<String> roles, List<String> permissions) {
            super(account.username(), account.passwordHash(), "ACTIVE".equals(account.status()),
                    true, true, true, List.of());
            this.userId = account.id();
            this.roles = List.copyOf(roles);
            this.permissions = List.copyOf(permissions);
        }
    }
}
