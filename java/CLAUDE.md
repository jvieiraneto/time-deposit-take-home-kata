# CLAUDE.md – Time Deposit Kata (XA Bank)

## Context
Take-home refactoring kata. `../README.md` (repo root) is the source of truth for requirements. This folder (`java/`) is the project root for the solution: run Claude Code and Maven from here.
- Work only inside `java/`. The one exception is `.github/workflows/` at the repo root (GitHub only reads it there), with jobs running in `java/`. Never touch the other language folders; the root `README.md` only gets a short pointer to `java/README.md`.
- Solution docs (how to run, Swagger instructions, assumptions, design decisions, AI usage) live in `README.md` in this folder.
- `origin` is the personal fork. Never push to `upstream` (ikigai-digital), never open PRs there.

## Hard rules (never break)
1. `org.ikigaidigital.TimeDeposit`: package, constructor, fields, getters and setters stay exactly as they are. Do not add fields to it either.
2. `org.ikigaidigital.TimeDepositCalculator.updateBalance(List<TimeDeposit>)`: class, package and signature stay. Its observable behaviour must stay identical, including these quirks:
   - interest is computed in `double` with the exact expression `balance * rate / 12` (operand order matters in floating point: `balance * (rate / 12)` gives different results)
   - interest is rounded with `new BigDecimal(interest).setScale(2, HALF_UP)`, **not** `BigDecimal.valueOf` (e.g. basic, balance 18.00 → +0.01, not +0.02), then added to the `double` balance
   - basic: 1% if days > 30; student: 3% if days > 30 and days < 366; premium: 5% if days > 45
   - plan type match is case-sensitive; unknown plan type → no interest; null plan type or balance → NullPointerException
   - each call applies one month of interest and does not change `days`; withdrawals play no part in the calculation
3. Exactly TWO REST endpoints: retrieve all time deposits, and update all balances. No other endpoints. Swagger UI and `/v3/api-docs` are documentation tooling, not API endpoints. No Actuator.
4. GET response fields: `id`, `planType`, `balance`, `days`, `withdrawals`.
5. Tables and columns as in the README, in PostgreSQL's snake_case: `time_deposits` (id, plan_type, days, balance) and `withdrawals` (id, time_deposit_id FK, amount, date), every column `NOT NULL`. Code and JSON keep the README's camelCase.
6. Invalid-input and exception handling are not required. Do not add them.
7. Every assumption → a short code comment where it applies + an entry in the "Assumptions" section of `README.md`.

## Stack
Java 17 (the version reviewers are guaranteed to have; compiled with `maven.compiler.release=17`, so it also runs on newer JDKs), Spring Boot 4.1.x, Maven Wrapper (`./mvnw`), PostgreSQL, Flyway, Spring Data JPA, springdoc-openapi 3.x, JUnit, AssertJ, Testcontainers 2 (PostgreSQL), ArchUnit, JaCoCo, PIT, docker-compose for the local DB.
- Spring Boot 4, not 3: modular starters (`spring-boot-starter-webmvc`, `spring-boot-starter-flyway`, per-module test starters), Jackson 3 (`tools.jackson`), Hibernate 7, Jakarta EE 11, Testcontainers 2 artifact and package names. Check every dependency, annotation and import against the Boot 4 docs before adding it; Boot 3 examples often do not apply.
- No Lombok, no MapStruct: records and small hand-written mappers.
- Every dependency must be used. Remove any that ends up unused.

## API contract (code-first + snapshot)
- Controllers and request/response records are documented with springdoc annotations (`@Tag`, `@Operation`, `@ApiResponse`, `@Schema`).
- The generated contract is committed as `docs/openapi.yaml`.
- An integration test compares `/v3/api-docs.yaml` with the committed file and fails on any difference: an API change must be deliberate and shows up in the diff.

## Architecture: Hexagonal
Base package `org.ikigaidigital`.
- Root package: `TimeDeposit` and `TimeDepositCalculator` stay here (moving them is a breaking change). They are the shared legacy domain; the calculator becomes a facade delegating to interest policies.
- `domain.interest`: Strategy pattern, one policy per plan type, plus a registry (Open/Closed). Unknown plan types resolve to a zero-interest policy (Null Object). Each policy keeps the legacy expression exactly and takes `(balance, days)`, so `domain` never depends on the root package; the rounding stays in one place in the calculator. The 30-day grace period is checked in the calculator before the plan type is read, as the original did (pinned by the null plan type tests); a future plan with another grace period moves that check into the policies.
- `domain.model`: read model for the GET (a deposit with its withdrawals), since `TimeDeposit` cannot gain fields.
- `domain.port.in`: use case interfaces. `domain.port.out`: repository interfaces.
- `application.service`: implements `domain.port.in` using `domain.port.out`.
- `adapter.in.web`: the controller, the response records (`response`) and `TimeDepositRestMapper` (`mapper`); it calls `domain.port.in` only.
- `adapter.out.persistence`: the adapters implementing `domain.port.out` (Spring components) and their Spring Data repositories, package-private; `entity` holds the JPA entities and `mapper` the entity-to-domain conversion. Those two are public only because Java has no sub-package visibility; ArchUnit keeps them inside the adapter.
- `infrastructure.config`: the legacy calculator bean (the class cannot gain annotations) and the OpenAPI definition.

Dependency rules, enforced by ArchUnit tests:
- `domain` depends on nothing outside the JDK; the root legacy classes depend only on `domain`.
- `domain` is the Spring-free core. `application` orchestrates it: it depends only on `domain` and the legacy classes, the only Spring it uses is `@Service` and `@Transactional`, and it logs through SLF4J.
- Adapters never depend on each other, and the web adapter uses only the input ports.

Money: `BigDecimal` at the persistence and API boundaries; convert to `Double` only to call the legacy calculator. The conversion back to `BigDecimal` lives in one place, is tested, and its rounding is justified in a comment.

## Comments
- Comment the *why*, never the *what*. No comment that restates the code, no Javadoc on getters, trivial methods or obvious classes.
- Do comment: assumptions (rule 7), the legacy quirks of hard rule 2 where they are preserved, and short Javadoc on public contracts (ports, use cases, the interest policy interface).
- The API is documented through the springdoc annotations.

## Testing and quality gates
No step is done without tests proportional to its risk. Write the test first (TDD).
- **Characterization first**, before any refactor, against the untouched legacy code: each plan; unknown plan; boundaries 30/31, 45/46, 365/366 days; the rounding cases (basic 18.00, 90.00, 126.00); several deposits in one list.
- **Oracle for risky refactors**: while legacy code is being refactored, a verbatim copy of the original in test sources is compared with the new code over thousands of seeded random inputs; it is removed in its own commit once the refactor is proven, because it freezes the old behaviour.
- **Unit tests** for each policy and the registry; boundary tests with `@ParameterizedTest`.
- **Integration tests** (`*IT`, failsafe) with Testcontainers PostgreSQL: both endpoints end to end, the persistence adapter, and the contract snapshot test. No mocks for what an integration test is meant to validate.
- **Test style**: names state the behaviour (`premiumPlan_doesNotEarnInterest_upTo45Days`); given/when/then structure; assertions on exact values (balances compared as `BigDecimal` or exact `double`); no assertion-free or tautological tests.
- **Gates**, all failing the build:
  1. JaCoCo 100% line and 100% branch coverage on `./mvnw verify`.
  2. PIT on `domain`, `application` and the root legacy classes; every surviving mutant is either killed or justified as equivalent in `docs/MUTATION_EQUIVALENTS.md`.
  3. No `@Disabled` or skipped tests.
  4. Compiler runs with `-Xlint:all -Werror`.
- Any exclusion from coverage or mutation (e.g. the Spring Boot `main` class) is listed with its technical reason in `README.md`. Never lower a gate silently.
- Run commands from this folder: `./mvnw verify` runs the tests and every gate (coverage, mutation); reports in `target/site/jacoco/` and `target/pit-reports/`.
- After a deliberate API change, `OpenApiContractIT` fails and writes the new contract to `target/openapi.yaml`; review it and copy it over `docs/openapi.yaml`.

## Workflow
1. Plan each item before coding (endpoint behaviour, batching, pagination, table naming and similar decisions belong to that plan). Wait for my approval.
2. One small step at a time, TDD. After each step, `./mvnw verify` is green.
3. Atomic commits, Conventional Commits (`test:`, `refactor:`, `feat:`, `build:`, `ci:`, `docs:`, `chore:`). One logical change per commit. Show me the message and wait for approval before committing.
4. Keep the "AI-assisted development" section of `README.md` current: tools and configuration used, which parts were AI-assisted, and how each output was verified (tests, oracle, PIT, human review of the diff).

## Definition of done (self-review the full diff before each commit)
- No dead code: unused classes, methods, imports, parameters, dependencies, properties or config.
- No TODOs, commented-out code, debug output or speculative abstractions. Extensibility is required only along the interest-policy axis.
- Hard rules above all hold; still exactly two endpoints.
- New assumptions are commented in code and listed in `README.md`.
- All gates green.
