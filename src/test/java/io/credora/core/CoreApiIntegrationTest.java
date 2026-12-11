package io.credora.core;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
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

    @BeforeAll
    static void seedAndVerify() throws Exception {
        // Spring Framework 7.1's JUnit extension requires Jupiter 6.
        // Start the full application directly to exercise it with Jupiter 5.
        context = new SpringApplicationBuilder(CredoraCoreApplication.class).run(
                "--server.port=0", "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                "--spring.datasource.username=" + POSTGRES.getUsername(),
                "--spring.datasource.password=" + POSTGRES.getPassword());
        mvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) context).build();
        var dataSource = context.getBean(DataSource.class);
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            statement.execute("SET credora.allow_seed_reset = 'on'");
            String seed = Files.readString(Path.of("scripts/seed-data.sql"));
            statement.execute(seed);
            statement.execute(seed);
            statement.execute(Files.readString(Path.of("scripts/verify-seed-data.sql")));
            statement.execute("RESET credora.allow_seed_reset");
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
        assertThat(paths.size()).isEqualTo(17);
        for (var entry : paths.properties()) {
            var operation = entry.getValue().get("get");
            assertThat(operation.get("description").asString())
                    .contains("Example request");
            var success = operation.path("responses").path("200").path("content").path("application/json");
            assertThat(success.has("schema")).isTrue();
            assertThat(success.has("example")).isTrue();
        }
    }
}
