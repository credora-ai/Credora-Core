package io.credora.core;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.sql.DriverManager;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;

import javax.sql.DataSource;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import io.credora.core.config.JwtProperties;
import liquibase.Liquibase;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers(disabledWithoutDocker = true)
class CoreApiIntegrationTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("credora_test");

    private static ConfigurableApplicationContext context;
    private static MockMvc mvc;

    @TempDir
    static Path keys;
    private static KeyPair pair;
    private static MockMvc anonymous;
    private static String customer;
    private static String directory;
    private static String combined;

    private static String pem(String type, byte[] bytes) throws Exception {
        String body = Base64.getMimeEncoder().encodeToString(bytes);
        return Files.writeString(keys.resolve(type + ".pem"),
                "-----BEGIN " + type + " KEY-----\n" + body + "\n-----END " + type + " KEY-----\n")
                .toUri().toString();
    }

    @BeforeAll
    static void seedAndVerify() throws Exception {
        // Spring Framework 7.1's JUnit extension requires Jupiter 6.
        // Start the full application directly to exercise it with Jupiter 5.
        pair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        context = new SpringApplicationBuilder(CredoraCoreApplication.class).run(
                "--credora.jwt.private-key=" + pem("PRIVATE", pair.getPrivate().getEncoded()),
                "--credora.jwt.public-key=" + pem("PUBLIC", pair.getPublic().getEncoded()),
                "--credora.jwt.issuer=credora-core",
                "--credora.jwt.lifetime=1h",
                "--server.port=0", "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                "--spring.datasource.username=" + POSTGRES.getUsername(),
                "--spring.datasource.password=" + POSTGRES.getPassword());
        anonymous = MockMvcBuilders.webAppContextSetup((WebApplicationContext) context)
                .addFilters(context.getBean(FilterChainProxy.class)).build();
        var dataSource = context.getBean(DataSource.class);
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            statement.execute("SET credora.allow_seed_reset = 'on'");
            String seed = Files.readString(Path.of("scripts/seed-data.sql"));
            statement.execute(seed);
            statement.execute(seed);
            statement.execute(Files.readString(Path.of("scripts/verify-seed-data.sql")));
            statement.execute("RESET credora.allow_seed_reset");
            // Exercise audience filtering even when a role has grants for future services.
            statement.execute("""
                    INSERT INTO role_permission
                    SELECT r.id, p.id FROM role r CROSS JOIN permission p
                    WHERE r.code = 'DIRECTORY' AND p.code IN ('ai:chat', 'mcp:access')
                    """);
            // Only the test fixture may inspect all customers across the original API contracts.
            statement.execute("INSERT INTO user_role SELECT 4, id FROM role WHERE code IN ('DIRECTORY', 'SUPPORT')");
            statement.execute("""
                    INSERT INTO user_credential (user_id, password_hash)
                    SELECT 4, password_hash FROM user_credential WHERE user_id = 1
                    """);
        }
        customer = login("customer01");
        directory = login("customer02");
        combined = login("customer03");
        mvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) context)
                .addFilters(context.getBean(FilterChainProxy.class))
                .defaultRequest(get("/").header("Authorization", "Bearer " + login("customer04"))).build();
    }

    private static String login(String username) throws Exception {
        var result = anonymous.perform(post("/api/v1/auth/login").contentType("application/json")
                        .content("""
                                {"username":"%s","password":"credora-demo"}
                                """.formatted(username)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andReturn();
        assertThat(result.getRequest().getSession(false)).isNull();
        return JsonMapper.shared().readTree(result.getResponse().getContentAsByteArray()).get("accessToken").asString();
    }

    @Test
    void loginIssuesSignedStatelessToken() {
        assertThat(context.getBean(JwtProperties.class).audience())
                .containsExactly("credora-core", "credora-ai", "credora-mcp-server");
        var decoder = context.getBean(JwtDecoder.class);
        var token = decoder.decode(customer);
        assertThat(token.getHeaders().get("alg")).isEqualTo("RS256");
        assertThat(token.getClaims()).containsOnlyKeys("iss", "aud", "sub", "user_id", "iat", "exp", "roles", "scope");
        assertThat(token.getClaimAsString("iss")).isEqualTo("credora-core");
        assertThat(token.getAudience()).containsExactly("credora-core");
        assertThat(token.getSubject()).isEqualTo("customer01");
        assertThat(token.getClaims().get("user_id")).isEqualTo(1L);
        assertThat(token.getClaimAsStringList("roles")).containsExactly("CUSTOMER");
        assertThat(token.getExpiresAt()).isEqualTo(token.getIssuedAt().plusSeconds(3600));
        assertThat(decoder.decode(directory).getClaimAsString("scope")).isEqualTo("financier:read merchant:read");
        var multi = decoder.decode(combined);
        assertThat(multi.getClaimAsStringList("roles")).containsExactly("CUSTOMER", "DIRECTORY");
        assertThat(multi.getClaimAsString("scope")).isEqualTo(
                "credit-application:read credit-facility:read financier:read installment:read merchant:read "
                + "payment:read purchase:read user:read wallet-transaction:read wallet:read");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/users/1", "/users/1/wallet", "/users/1/wallet/transactions", "/users/1/credits",
            "/users/1/payments", "/users/1/purchases", "/users/1/installments/overdue", "/users/1/installments/next",
            "/credits/1", "/credits/1/installments", "/credit-applications/61", "/payments/1021", "/purchases/11"})
    void requiresBothOwnershipAndScope(String path) throws Exception {
        String url = "/api/v1" + path;
        anonymous.perform(get(url)).andExpect(status().isUnauthorized());
        anonymous.perform(get(url).header("Authorization", "Bearer " + customer)).andExpect(status().isOk());
        anonymous.perform(get(url).header("Authorization", "Bearer " + combined)).andExpect(status().isForbidden());
    }

    @Test
    void enforcesScopesAndSearchRestrictions() throws Exception {
        anonymous.perform(get("/api/v1/users/2/wallet").header("Authorization", "Bearer " + directory))
                .andExpect(status().isForbidden());
        anonymous.perform(get("/api/v1/users?userId=2").header("Authorization", "Bearer " + customer))
                .andExpect(status().isForbidden());
        anonymous.perform(get("/api/v1/financiers").header("Authorization", "Bearer " + customer))
                .andExpect(status().isForbidden());
        anonymous.perform(get("/api/v1/financiers").header("Authorization", "Bearer " + directory))
                .andExpect(status().isOk());
        anonymous.perform(get("/api/v1/merchants").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"issuer", "audience", "expired", "no-exp", "signature", "algorithm", "no-id"})
    void rejectsInvalidToken(String defect) throws Exception {
        var claims = new JWTClaimsSet.Builder().subject("customer01")
                .issuer(defect.equals("issuer") ? "other" : "credora-core")
                .audience(defect.equals("audience") ? "credora-ai" : "credora-core")
                .claim("scope", "merchant:read");
        if (!defect.equals("no-id")) {
            claims.claim("user_id", 1L);
        }
        if (!defect.equals("no-exp")) {
            claims.expirationTime(Date.from(Instant.now().plusSeconds(defect.equals("expired") ? -1 : 300)));
        }
        var algorithm = defect.equals("algorithm") ? JWSAlgorithm.RS512 : JWSAlgorithm.RS256;
        var jwt = new SignedJWT(new JWSHeader(algorithm), claims.build());
        var signer = defect.equals("signature") ? KeyPairGenerator.getInstance("RSA").generateKeyPair() : pair;
        jwt.sign(new RSASSASigner((RSAPrivateKey) signer.getPrivate()));
        anonymous.perform(get("/api/v1/merchants").header("Authorization", "Bearer " + jwt.serialize()))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @CsvSource({"customer01,wrong", "unknown,credora-demo", "customer06,credora-demo"})
    void rejectsInvalidLogin(String username, String password) throws Exception {
        anonymous.perform(post("/api/v1/auth/login").contentType("application/json")
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void preservesLegacyRolesThroughMigrationAndRollback() throws Exception {
        try (var connection = DriverManager.getConnection(POSTGRES.getJdbcUrl(),
                POSTGRES.getUsername(), POSTGRES.getPassword());
             var statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA upgrade_test");
            connection.setSchema("upgrade_test");
            try (var liquibase = new Liquibase("db/changelog/db.changelog-master.yaml",
                    new ClassLoaderResourceAccessor(), new JdbcConnection(connection))) {
                liquibase.update(4, "");
                statement.execute("""
                        INSERT INTO users (first_name, last_name, national_id, username, mobile, email, status)
                        VALUES ('A','B','1','first','1','a@example.test','ACTIVE'),
                               ('C','D','2','second','2','b@example.test','ACTIVE');
                        INSERT INTO user_role VALUES (1,'CUSTOMER'), (1,'LEGACY'), (2,'CUSTOMER')
                        """);
                connection.commit();
                liquibase.update(1, "");
                try (var rows = statement.executeQuery("""
                        SELECT string_agg(ur.user_id || ':' || r.code, ',' ORDER BY ur.user_id, r.code)
                        FROM user_role ur JOIN role r ON r.id = ur.role_id
                        """)) {
                    assertThat(rows.next()).isTrue();
                    assertThat(rows.getString(1)).isEqualTo("1:CUSTOMER,1:LEGACY,2:CUSTOMER");
                }
                liquibase.rollback(1, "");
                try (var rows = statement.executeQuery("""
                        SELECT string_agg(user_id || ':' || role, ',' ORDER BY user_id, role) FROM user_role
                        """)) {
                    assertThat(rows.next()).isTrue();
                    assertThat(rows.getString(1)).isEqualTo("1:CUSTOMER,1:LEGACY,2:CUSTOMER");
                }
            }
        }
    }

    @AfterAll
    static void closeApplication() {
        if (context != null) {
            context.close();
        }
    }

    @ParameterizedTest
    @CsvSource({
        "/api/v1/users?userId=1, $.items[0].id, 1",
        "/api/v1/users?nationalId=SIM-0001, $.items[0].id, 1",
        "/api/v1/users?username=customer01, $.items[0].id, 1",
        "/api/v1/users?mobile=%2B12025550101, $.items[0].id, 1",
        "/api/v1/users/1, $.username, customer01",
        "/api/v1/users/1/credits, $.totalElements, 2",
        "/api/v1/credits/1, $.availableAmount, 0.0",
        "/api/v1/credits/1, $.outstandingDebt, 850.0",
        "/api/v1/credit-applications/61, $.status, REJECTED",
        "/api/v1/credits/1/installments, $.items[1].status, PARTIALLY_PAID",
        "/api/v1/users/1/installments/overdue, $.items[0].remainingAmount, 50.0",
        "/api/v1/users/1/installments/next, $.id, 104",
        "/api/v1/users/1/wallet, $.balance, 1000.0",
        "/api/v1/users/1/wallet/transactions?type=DEBIT&status=SUCCESSFUL, $.totalElements, 2",
        "/api/v1/payments/1021, $.status, SUCCESSFUL",
        "/api/v1/payments/1022, $.failureReason, Insufficient wallet funds",
        "/api/v1/users/1/payments?status=FAILED, $.items[0].status, FAILED",
        "/api/v1/merchants?name=aurora&status=ACTIVE, $.totalElements, 1",
        "/api/v1/merchants/1, $.code, M001",
        "/api/v1/users/1/purchases?status=COMPLETED, $.totalElements, 4",
        "/api/v1/purchases/11, $.status, COMPLETED",
        "/api/v1/financiers?status=INACTIVE, $.totalElements, 1"
    })
    void seededApiContracts(String url, String path, String expected) throws Exception {
        mvc.perform(get(URI.create(url))).andExpect(status().isOk())
                .andExpect(jsonPath(path).value(is(expected), String.class));
    }

    @Test
    void distinguishesInvalidQueriesMissingParentsAndEmptyResults() throws Exception {
        mvc.perform(get("/api/v1/users")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SEARCH_CRITERIA"));
        mvc.perform(get("/api/v1/users/999/credits")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
        mvc.perform(get("/api/v1/users/50/credits")).andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));
        mvc.perform(get("/api/v1/users/50/installments/next")).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/users?userId=1&username=customer02")).andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));
        mvc.perform(get("/api/v1/merchants?sort=missing")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/merchants?size=101")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/financiers?status=unknown")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        mvc.perform(get("/api/v1/users/0")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/users")).andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("GET")))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void paginatesWithStableOrdering() throws Exception {
        mvc.perform(get("/api/v1/merchants?page=1&size=2&sort=id,desc"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].id").value(18))
                .andExpect(jsonPath("$.items[1].id").value(17))
                .andExpect(jsonPath("$.totalElements").value(20));
    }

    @Test
    void publishesToolContracts() throws Exception {
        var result = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/users'].get.operationId").value("searchUsers"))
                .andExpect(jsonPath("$.paths['/api/v1/users/{id}/installments/next'].get.responses['204']").exists())
                .andExpect(jsonPath("$.components.schemas.ProblemDetail.properties.code").exists())
                .andExpect(jsonPath("$.components.schemas.PaymentResponse.properties.paidAt.type",
                        org.hamcrest.Matchers.hasItems("string", "null")))
                .andExpect(jsonPath("$.components.schemas.PaymentResponse.properties.paidAt.format").value("date-time"))
                .andReturn();
        var paths = JsonMapper.shared()
                .readTree(result.getResponse().getContentAsByteArray()).get("paths");
        assertThat(paths.size()).isEqualTo(18);
        for (var entry : paths.properties()) {
            if (entry.getKey().equals("/api/v1/auth/login")) {
                assertThat(entry.getValue().has("post")).isTrue();
                continue;
            }
            var operation = entry.getValue().get("get");
            assertThat(operation.path("security").get(0).has("bearerAuth")).isTrue();
            assertThat(operation.get("description").asString())
                    .contains("Example request");
            var success = operation.path("responses").path("200").path("content").path("application/json");
            assertThat(success.has("schema")).isTrue();
            assertThat(success.has("example")).isTrue();
        }
    }
}
