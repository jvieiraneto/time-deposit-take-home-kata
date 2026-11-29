# Roadmap

Delivery phases, in order. Each phase is planned and executed in small, test-first steps with atomic commits (see `CLAUDE.md`, Workflow). Open decisions are settled in the plan of their phase and recorded in `README.md`.

| # | Phase | Status |
|---|---|---|
| 1 | Safety net | ✅ |
| 2 | Build and quality gates | ✅ |
| 3 | Interest refactor | ✅ |
| 4 | Persistence | ✅ |
| 5 | API | ✅ |
| 6 | CI and delivery | 🔲 |

## 1. Safety net
Pin the current behaviour of `TimeDepositCalculator.updateBalance` before anything changes, on the original build.
- Characterization tests: each plan and its days window (30/31, 45/46, 365/366), unknown and differently cased plan types, the half-up rounding of the exact binary value and the operand order it depends on, lists, repeated calls, null inputs.
- Oracle test: a verbatim copy of the original algorithm in test sources, compared with the calculator over thousands of seeded random inputs.
- **Done when:** both suites are green against the untouched legacy code, and deliberately breaking the calculator makes them fail.

## 2. Build and quality gates
Move to the target build without touching production code.
- Maven Wrapper, Spring Boot 4.1 parent (starters are added in the phase that uses them), `maven.compiler.release=17`, `-Xlint:all -Werror`.
- JaCoCo check at 100% line and branch coverage; PIT (STRONGER mutators, 100% threshold) on the legacy classes, extended to the domain and application in Phase 3. Both run in `./mvnw verify`.
- **Done when:** the Phase 1 tests pass unchanged on the new build, and each gate fails the build when broken.

## 3. Interest refactor
Make interest rules extensible while `TimeDeposit` and the `updateBalance` signature and behaviour stay as they are.
- One interest policy per plan (Strategy), a zero-interest policy for unknown plan types, a policy registry, and the calculator as a facade that keeps the rounding.
- The 30-day grace period stays in the calculator, checked before the plan type is read as the original did; a plan with another grace period would move it into the policies.
- Once the refactor is proven, remove the oracle in its own commit: it freezes the old behaviour, and new requirements are expected to change it.
- **Done when:** Phase 1 tests pass unchanged, PIT reports no unjustified survivor, and a new plan means one new policy class plus its registration.

## 4. Persistence
Store time deposits and withdrawals in PostgreSQL.
- Flyway schema for the README tables in PostgreSQL's snake_case (`time_deposits`, `withdrawals`); docker-compose for the local database, with demo data that the tests leave out.
- Domain read model (a deposit with its withdrawals) and output port; a JPA adapter with its entities and an entity-to-domain mapper.
- `NOT NULL` on every required column (README), so invalid rows, such as a null plan type or balance, never reach the calculator, which keeps the original behaviour for them.
- Integration tests (`*IT`, failsafe) on Testcontainers PostgreSQL, included in the coverage gate.
- ArchUnit rules: the domain depends only on the JDK, the legacy classes only on the domain, and the JPA entities and mappers stay inside the persistence adapter.
- **Decisions:** amounts are `NUMERIC(15, 2)` (what a `double` holds exactly); one join-fetch query loads deposits and withdrawals; balance updates go out in JDBC batches; ids are not generated, since the API never creates rows; the `Double`/`BigDecimal` conversion is done once, in the Phase 5 service.
- **Done when:** the adapters are covered by integration tests against a real database.

## 5. API
Expose exactly two endpoints: retrieve all time deposits, and update all balances.
- Use case ports and one `@Service` per use case (the update runs in one transaction, converting `BigDecimal` to the legacy `Double` and back in one place); the legacy calculator is a bean declared in `infrastructure.config`.
- ArchUnit: the application depends only on the domain, the legacy classes and Spring's stereotype and transaction annotations; adapters independent of each other; the web adapter uses only the input ports.
- Controller and response records documented with springdoc; the contract committed as `docs/openapi.yaml`, guarded by a snapshot test.
- End-to-end integration tests for both endpoints over real HTTP and PostgreSQL.
- **Decisions:** `GET /time-deposits` returns every deposit as a JSON array, not paginated (the README asks for all of them); `POST /time-deposits/balance-updates` answers 204, POST because each call applies another month; withdrawals are `{id, amount, date}` with ISO dates.
- **Done when:** both endpoints work end to end from Swagger UI and the contract test passes.

## 6. CI and delivery
- GitHub Actions running `./mvnw verify` (tests, coverage and mutation gates) on Java 17, the guaranteed version, and Java 25, the latest LTS.
- `README.md`: how to run, how to call the endpoints from Swagger, assumptions, design decisions, quality gates and any justified exclusion, AI-assisted development.
- A pointer to `java/README.md` in the root README; final code review and dead-code sweep.
- **Done when:** CI is green on `main` and a fresh clone runs by following the README alone.
