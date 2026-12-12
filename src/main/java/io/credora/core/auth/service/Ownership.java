package io.credora.core.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class Ownership {

    private final JdbcClient jdbc;

    public boolean user(Jwt jwt, long id) {
        return Long.valueOf(id).equals(jwt.getClaim("user_id"));
    }

    public boolean application(Jwt jwt, long id) {
        return owns(jwt, id, "SELECT 1 FROM credit_applications WHERE id = ? AND user_id = ?");
    }

    public boolean credit(Jwt jwt, long id) {
        return owns(jwt, id, "SELECT 1 FROM credit_facilities WHERE id = ? AND user_id = ?");
    }

    public boolean payment(Jwt jwt, long id) {
        return owns(jwt, id, """
                SELECT 1 FROM payments p
                JOIN installments i ON i.id = p.installment_id
                JOIN credit_facilities c ON c.id = i.credit_facility_id
                WHERE p.id = ? AND c.user_id = ?
                """);
    }

    public boolean purchase(Jwt jwt, long id) {
        return owns(jwt, id, """
                SELECT 1 FROM purchases p
                JOIN credit_facilities c ON c.id = p.credit_facility_id
                WHERE p.id = ? AND c.user_id = ?
                """);
    }

    private boolean owns(Jwt jwt, long id, String query) {
        return jdbc.sql(query).param(id).param(jwt.<Long>getClaim("user_id"))
                .query(Integer.class).optional().isPresent();
    }
}
