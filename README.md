# Credora Core

Credora is an educational purchase-credit and lending simulation. A financier funds an approved facility upfront. The customer can spend the allocation at contracted merchants, and an installment schedule starts when the facility activates. The customer owes those installments even if the credit goes unused. Credora can collect repayments from a separate cash wallet and, in the business model, transfer collections to the financier.

This repository contains the read-only backend for investigating those records. It gives future AI applications a realistic data source for answering operations questions about applications, balances, purchases and payment failures.

## Learning Objectives

| Track | Roadmap |
| --- | --- |
| AI Software Engineering | LLM fundamentals, prompt engineering, Spring AI, LangChain4j, embeddings and semantic search, vector databases and pgvector, RAG and advanced RAG, tool calling, practical Python for AI engineering, AI evaluation and testing |
| Agentic AI Engineering | Model Context Protocol (MCP), AI agents, agent orchestration, multi-agent systems, workflow and state management, human-in-the-loop, AI security and guardrails |
| AI Platform Engineering | LLM gateway, model routing and fallback, semantic caching, rate limiting and token management, LLMOps, AI observability, AI application deployment and CI/CD |

## Architecture

| Application | Status | Responsibility |
| --- | --- | --- |
| `credora-core` | Implemented | Financial domain services, read-only REST APIs, persistence and test data |
| `credora-ai` | Planned | LLM integration, chat, tool calling and agent orchestration |
| `credora-mcp` | Planned, optional | Standalone MCP server that wraps selected financial APIs as tools |
| `credora-web` | Planned | Operations frontend for financial investigations and assistant conversations |

```mermaid
flowchart LR
    Ops[Operations team] --> Web[credora-web · planned]
    Web --> AI[credora-ai · planned]
    AI -->|Tool calling| Core[credora-core · implemented]
    AI -->|MCP tools| MCP[credora-mcp · planned]
    MCP -->|GET financial APIs| Core
    Core --> DB[(PostgreSQL)]
```

## Current Implementation

The 17 GET APIs read ten financial domain entities through feature-based controllers, transactional services and Spring Data repositories. MapStruct maps entities to response records. Liquibase creates and indexes the PostgreSQL schema, and Hibernate validates it at application startup. SQL fixtures and PostgreSQL Testcontainers cover financial reconciliation, migrations, and the API contract.

## Domain Model

| Entity | Responsibility |
| --- | --- |
| User | Identifiable fictional customer and account status |
| Financier | Provider funding applications and facilities |
| CreditApplication | Requested terms and approval, rejection or pending decision |
| CreditFacility | Activated purchase credit, funded allocation and available amount |
| Installment | Scheduled principal, due date and confirmed paid amount |
| Wallet | Customer’s cash balance and optimistic version |
| WalletTransaction | Deposit or debit attempt, with a payment link for successful installment debits |
| Payment | Installment payment attempt, method, result and failure reason |
| Merchant | Contracted shop, category and status |
| Purchase | Purchase attempt linked to a facility and merchant |

```mermaid
erDiagram
    USER ||--o{ CREDIT_APPLICATION : submits
    USER ||--o{ CREDIT_FACILITY : holds
    USER ||--|| WALLET : owns
    FINANCIER ||--o{ CREDIT_APPLICATION : considers
    FINANCIER ||--o{ CREDIT_FACILITY : funds
    CREDIT_APPLICATION ||--o| CREDIT_FACILITY : produces
    CREDIT_FACILITY ||--|{ INSTALLMENT : schedules
    CREDIT_FACILITY ||--o{ PURCHASE : funds
    MERCHANT ||--o{ PURCHASE : receives
    INSTALLMENT ||--o{ PAYMENT : receives
    WALLET ||--o{ WALLET_TRANSACTION : records
    PAYMENT o|--o| WALLET_TRANSACTION : reconciles
```

**Allocated credit** is the original limit. **Available credit** is the allocation less completed purchases. **Outstanding installment debt** is scheduled principal less successful installment payments. **Cash wallet balance** is successful deposits less successful debits. A repayment reduces debt and may debit the wallet. Available purchase credit changes with completed purchases.

## Technology Stack

- Java 21 and Maven Wrapper build and package the application.
- Spring Boot 4.2.0 and Spring Web MVC serve the HTTP APIs.
- Spring Data JPA and Hibernate query PostgreSQL and map rows to entities.
- Liquibase owns schema creation and migration history. Hibernate runs with `ddl-auto: validate`.
- Jakarta Bean Validation checks HTTP inputs. Lombok supplies getters and constructor injection. MapStruct generates DTO mapping implementations.
- SpringDoc generates OpenAPI and serves Swagger UI.
- JUnit 5, Mockito, MockMvc and PostgreSQL Testcontainers cover service behavior and integration.

## Getting Started

Install JDK 21, Docker with Compose, and curl. Maven is available through the wrapper. The first build and database start need access to Maven Central and the container registry.

Start the development database and export application settings.

```bash
docker compose up -d --wait postgres
export DB_URL=jdbc:postgresql://localhost:5432/credora_dev
export DB_USERNAME=credora
export DB_PASSWORD=credora_dev
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Application startup applies the Liquibase changelog before Hibernate validates the schema. Restarting applies any new changesets. The development profile binds HTTP to loopback by default. Change `DB_PORT` when starting Compose and update `DB_URL` if port 5432 is occupied. Outside the development profile, supply all three database variables explicitly.

With the application running, open Swagger UI at [localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html) or the [OpenAPI JSON](http://localhost:8080/v3/api-docs).

Seed the database from another terminal after startup. **Seeding replaces all ten domain tables and resets their identities.** The script checks the database name and requires explicit opt-in on the same connection. It preserves Liquibase migration history.

```bash
docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -U credora -d credora_dev \
  -c "SET credora.allow_seed_reset = 'on'" -f - < scripts/seed-data.sql

docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -U credora -d credora_dev \
  -f - < scripts/verify-seed-data.sql
```

Run the build and tests with Java 21.

```bash
./mvnw clean verify
```

Testcontainers starts a separate PostgreSQL database and runs migrations, seeds twice, and verifies the dataset before testing HTTP contracts. When Docker is unavailable, the integration tests are reported as skipped and unit tests still run. Use `mvnw.cmd` on Windows.

## API Reference

All routes use `GET` and start with `/api/v1`. Collection responses include `items`, `page`, `size`, `totalElements`, and `totalPages`.

| Path | Operation | Filters |
| --- | --- | --- |
| `/users` | Search customers | `userId`, `nationalId`, `username`, `mobile` |
| `/users/{id}` | Customer details | |
| `/users/{id}/credits` | Customer credit facilities and debt | `status` |
| `/credits/{id}` | Facility and financial totals | |
| `/credit-applications/{id}` | Application decision | |
| `/credits/{id}/installments` | Facility installment schedule | `status` |
| `/users/{id}/installments/overdue` | Past-due unpaid installments | `status` |
| `/users/{id}/installments/next` | Next unpaid installment due today or later | |
| `/users/{id}/wallet` | Cash wallet balance | |
| `/users/{id}/wallet/transactions` | Cash wallet transaction history | `type`, `status` |
| `/payments/{id}` | Installment payment attempt | |
| `/users/{id}/payments` | Installment payment history | `status`, `method` |
| `/merchants` | Merchant search and listing | `name`, `category`, `status` |
| `/merchants/{id}` | Merchant details | |
| `/users/{id}/purchases` | Customer purchases | `status`, `merchantId` |
| `/purchases/{id}` | Purchase details | |
| `/financiers` | Financial provider listing | `status` |

Search requires at least one exact, case-sensitive customer identifier. Multiple identifiers are combined with AND. Collection routes support `page` (default 0), `size` (default 20, maximum 100), and an endpoint-specific `sort=field,asc|desc`. Non-ID sorts break ties by ID ascending. Missing resources or parent IDs return `404`. Existing customers can have empty collection pages. The next-installment endpoint returns `204` if the customer exists and has no upcoming unpaid installment. Invalid requests return `400`. Error bodies use Problem Details with a machine-readable `code`.

```bash
curl 'http://localhost:8080/api/v1/users?nationalId=SIM-0001'
curl -G 'http://localhost:8080/api/v1/users' --data-urlencode 'mobile=+12025550101'
curl 'http://localhost:8080/api/v1/users/1/credits?sort=allocatedAmount,desc'
curl 'http://localhost:8080/api/v1/users/1/installments/overdue'
curl 'http://localhost:8080/api/v1/users/1/payments?status=FAILED&size=5'
```

See [API examples](docs/api-examples.md) for all 17 request and response examples.

## Test Data

[Seed SQL](scripts/seed-data.sql) creates 50 users, 5 financiers, 100 applications, 60 facilities, 600 installments, 50 wallets, 361 wallet transactions, 372 payments, 20 merchants and 232 purchases. IDs and scenarios are deterministic. Dates move with the seed run, so refreshing the data restores the intended overdue and upcoming windows.

[Verification SQL](scripts/verify-seed-data.sql) asserts minimum counts, referential integrity, installment principal, debt, wallet reconciliation, successful purchase totals and scenario coverage. [Test scenarios](docs/test-scenarios.md) provides fictional identifiers and expected results.

## Future AI Integration

Spring AI tool definitions can wrap the GET operations with typed parameters and response records. An optional standalone MCP server can expose the same capabilities to other clients. Both can rely on the same financial contract and use the caller’s authorized scope once access controls exist.

- **Operator:** “Why is SIM-0001 out of purchase credit?” **Assistant:** Search by national ID, list the facilities, filter completed purchases, then explain that facility 1 spent its full allocation and facility 41 still has 750 available.
- **Operator:** “Could the customer’s wallet cover the next installment?” **Assistant:** Look up the next unpaid installment and current cash balance, compare the amounts, and report any overdue balance separately.
- **Operator:** “Why did payment 1022 fail?” **Assistant:** Retrieve the attempt and explain the recorded insufficient funds reason. The current wallet balance reflects later transactions, so use the transaction history to explain the timing.

## Project Roadmap

- [x] Read-only financial APIs, PostgreSQL schema, reconciled fixtures and automated tests
- [ ] LLM fundamentals, prompt engineering, Spring AI and LangChain4j
- [ ] Tool calling and MCP, with a small operations prototype
- [ ] Embeddings, semantic search, pgvector, RAG and advanced retrieval
- [ ] Agents, orchestration, multi-agent workflows, persistent state and human review
- [ ] AI security, guardrails, evaluation and testing
- [ ] LLM gateway, routing and fallback, semantic caching, rate and token limits
- [ ] Practical Python for evaluations and data workflows, LLMOps and AI observability
- [ ] AI deployment, CI/CD and operations frontend

## Design Decisions and Limitations

Credora Core is an educational simulation and is not production-ready. It uses a single simulated currency at two decimal places, zero interest and fees, and a UTC business date. Installments due today count as upcoming. Debt uses confirmed paid amounts, and the fixture verifier reconciles them against successful payments.

Lazy to-one associations keep entity loads under control. Repositories fetch the associations each response needs, and facility pages aggregate debt with one grouped query. The database enforces row-level constraints and referential integrity. The fixture verifier checks cross-table monetary invariants. Processing payments, wallet deposits, purchases or settlements would require transactional write services that maintain those invariants.

The development API exposes fictional customer identifiers for local investigations. It has no production authentication or authorization, and it should only be used with fictional data on a trusted local network. Payment processing, approvals, credit activation, settlements and AI integrations are future work.
