# Time Deposit API (Java)

[![Java](https://github.com/jvieiraneto/time-deposit-take-home-kata/actions/workflows/java.yml/badge.svg)](https://github.com/jvieiraneto/time-deposit-take-home-kata/actions/workflows/java.yml)

Solution to the XA Bank time deposit refactoring kata. The requirements are in the [root README](../README.md).

- Exactly two endpoints: `GET /time-deposits` and `POST /time-deposits/balance-updates`.
- `TimeDeposit` and `TimeDepositCalculator.updateBalance` keep their signatures and their behaviour, down to the rounding.
- Interest rules are extensible: one policy per plan.
- Java 17+, Spring Boot 4.1, PostgreSQL, Flyway, springdoc (OpenAPI), Testcontainers, hexagonal architecture.

## Run it

You need JDK 17 or newer and Docker. From this folder:

```bash
docker compose up -d       # PostgreSQL
./mvnw spring-boot:run     # the API on http://localhost:8080
```

`application.yml` points the application at the PostgreSQL from `compose.yaml` and loads demo data: one deposit on each side of every interest limit.

**From IntelliJ:** open `java/pom.xml` as a project, start the database, and run `TimeDepositApplication`.

**Stop:** Ctrl+C, then `docker compose down -v`. The `-v` also removes the database volume, so the next start has the demo data at its starting balances; without it, the balances keep every update already applied.

## Call the endpoints from Swagger

1. Open **http://localhost:8080/swagger-ui/index.html**.
2. **GET /time-deposits → Try it out → Execute.** You get every time deposit with its withdrawals, ordered by id.
3. **POST /time-deposits/balance-updates → Try it out → Execute.** The answer is `204 No Content`: one month of interest has been applied to every balance.
4. Run the GET again. With the demo data, after the first update from a fresh start:
   - basic, 31 days: 1000.00 → 1000.83;
   - student, 365 days: 2000.00 → 2005.00;
   - premium, 46 days: 5000.00 → 5020.83;
   - the rest are unchanged (grace period, student after one year, premium up to 45 days).

   Each POST applies another month.

The same calls with curl:

```bash
curl -s http://localhost:8080/time-deposits
curl -s -X POST -o /dev/null -w '%{http_code}\n' http://localhost:8080/time-deposits/balance-updates   # 204
```

The contract is committed as [`docs/openapi.yaml`](docs/openapi.yaml), and is also served at `/v3/api-docs.yaml`.

## Tests and quality gates

`./mvnw verify` runs everything and fails the build if any gate is not met. The integration tests need Docker.

| Gate | What it checks |
|---|---|
| Tests | 91 unit tests and 21 integration tests (`*IT`, failsafe) on a real PostgreSQL started by Testcontainers. No mocks. |
| Coverage | JaCoCo: 100% of lines and branches, unit and integration tests together. Nothing is excluded. |
| Mutation | PIT with the STRONGER mutators, over the legacy classes, `domain` and `application`: every mutant must be killed (33/33). There are no equivalent mutants to justify. The adapters and configuration are checked by the integration tests on a real database instead. |
| Architecture | ArchUnit:<br>• `domain` depends only on the JDK;<br>• the legacy classes depend only on `domain`;<br>• `application` uses only `domain`, the legacy classes, Spring's `@Service`/`@Transactional` and SLF4J;<br>• adapters do not depend on each other;<br>• the web adapter uses only the input ports;<br>• JPA entities and mappers stay inside the persistence adapter. |
| Contract | `OpenApiContractIT` compares the published OpenAPI document with `docs/openapi.yaml`, so an API change shows up in the diff. |
| Compiler | `-Xlint:all -Werror`. |
| CI | GitHub Actions runs `./mvnw verify` on JDK 17 and 25 for every push and pull request. |

Reports are written to `target/site/jacoco/index.html` and `target/pit-reports/index.html`.

**How the tests are organised:**
- **Characterization:** 29 tests pin the original calculator, written against the untouched legacy code before any change. They cover every plan on both sides of its limits, unknown and differently cased plans, the half-up rounding of the exact binary value and the operand order it depends on, lists, repeated calls and null inputs. They still pass unchanged.
- **Unit:**
  - each interest policy and the policy registry;
  - the application services, against an in-memory repository and the real calculator, with a 21-row desk-check table whose expected values were worked out independently.
- **Integration:**
  - the schema constraints;
  - the persistence adapter, which loads in a single query and updates in a single JDBC batch;
  - the demo data;
  - both endpoints end to end over HTTP;
  - the contract.

## Design

```
adapter.in.web ──► domain.port.in ◄── application.service ──► domain.port.out ◄── adapter.out.persistence
(REST, springdoc)    (use cases)       (@Service)        │     (repository)        (JPA, Flyway)
                                                         ▼
                                    TimeDepositCalculator (legacy facade) ──► domain.interest (policies)
```

| Package | Contents |
|---|---|
| `org.ikigaidigital` | The shared legacy classes, `TimeDeposit` and `TimeDepositCalculator`, which stay here because moving them would break callers; plus the Spring Boot application. |
| `domain.interest` | `InterestPolicy` (Strategy): one class per plan (`BasicInterestPolicy`, `StudentInterestPolicy`, `PremiumInterestPolicy`). `InterestPolicies` is the registry, and resolves unknown plan types to `NO_INTEREST` (Null Object). |
| `domain.model`, `domain.port` | The read model (a deposit with its withdrawals, since `TimeDeposit` cannot gain fields), the use-case ports and the repository port. The domain is free of Spring. |
| `application.service` | One service per use case. `UpdateBalancesService` converts the stored `BigDecimal` balances to the calculator's `double` and back, in one place, inside one transaction. |
| `adapter.in.web` | The controller, response records and `TimeDepositRestMapper`. |
| `adapter.out.persistence` | The JPA adapter and repository (package-private), plus `entity` and `mapper` (`TimeDepositEntityMapper`). |
| `infrastructure.config` | The bean for the legacy calculator, and the OpenAPI definition. |

**Design decisions:**
- **`TimeDepositCalculator` is a facade.**
  - It keeps its signature and its no-argument constructor.
  - It checks the 30-day grace period, looks up the policy for the plan type and rounds the interest exactly as the original did: `new BigDecimal(double)` with HALF_UP. `BigDecimal.valueOf` would round some values differently, for example basic 18.00 gives +0.01, not +0.02.
  - The grace period stays in the calculator because the original reads the plan type only after day 30, and a null plan type must still fail at the same point.
- **Adding a plan** means one new `InterestPolicy` class and one entry in `InterestPolicies.standard()`.
- **The plan type is not an enum.** It stays a case-sensitive string, as in the legacy class. Unknown values are valid and earn no interest, and the registry is the one place that lists plan codes.
- **Persistence:**
  - Flyway owns the schema, and Hibernate only validates against it.
  - Deposits and withdrawals load in one join-fetch query, so there is no N+1.
  - Balance updates are dirty-checked and sent in JDBC batches (`hibernate.jdbc.batch_size`).
- **Updating all balances** loads every deposit, converts it to `TimeDeposit`, calls the legacy `updateBalance`, rounds each result to cents and writes it, all in one transaction. It logs how many deposits it updated.

## Assumptions

Each assumption is also commented in the code where it applies.

- **Names.** The README's table and column names are the logical model. In PostgreSQL they are snake_case (`time_deposits.plan_type`, `withdrawals.time_deposit_id`), because unquoted names are folded to lower case anyway. The API keeps the README's camelCase.
- **Required columns.** Every README column is `NOT NULL`, so a null plan type or balance never reaches the calculator, which would throw `NullPointerException` as the original does.
- **Ids.** They are assigned by whoever loads the data. The API never creates deposits or withdrawals, so there is no id generation.
- **Precision.** Amounts are `NUMERIC(15, 2)`: 15 significant digits is what a `double` holds exactly, so a balance survives the trip through the legacy calculator. A balance that would outgrow the column is rejected by the database, and the whole update rolls back.
- **Rates.** The plan rates are yearly, and each update applies a twelfth of them, as the legacy calculator does. Withdrawals play no part in the calculation, and `days` does not change.
- **No pagination.** `GET /time-deposits` returns every deposit, because the README asks for all of them. The update processes every deposit in one transaction, which assumes the volume fits in memory. At a much larger scale, it would process keyset-paginated chunks.
- **Update verb.** The update is a `POST` that answers `204`. It is not a `PUT`, because each call applies another month, so repeating it changes the result.
- **Demo data** is loaded by default, so a fresh clone has something to show. The tests leave it out (`src/test/resources/application.properties`) and start from empty tables. A real environment would set its own datasource (`SPRING_DATASOURCE_*`) and use only `classpath:db/migration`.
- **Invalid input.** Handling it is not required (README). Beyond the database constraints, there is no validation layer.

## AI-assisted development

**Tools:**
- [Claude Code](https://claude.com/claude-code), the CLI, with Claude Opus 5.5, used for planning, code, tests and documentation.
- The [superpowers](https://github.com/obra/superpowers) skills: brainstorming, writing-plans, executing-plans, test-driven-development and verification-before-completion.
- `planning-with-files`, for the per-phase plans.
- The IntelliJ IDEA MCP server, for one IDE check: why the run configuration was missing.

**Configuration in this repository:**
- [`CLAUDE.md`](CLAUDE.md): the rules the assistant works under. They cover the hard rules (no breaking changes, the legacy quirks to preserve, exactly two endpoints), the stack, the architecture and its dependency rules, testing and gates, comment style, the workflow and the definition of done.
- [`.claude/settings.json`](.claude/settings.json): the permissions. Maven, docker compose and read-only git are allowed. Pushing to the upstream repository, force-pushing, `git reset --hard` and `rm -rf` are denied.
- [`.claude/commands/dev-loop.md`](.claude/commands/dev-loop.md): `/dev-loop`, the custom command that drove the work. It takes the roadmap one item at a time, and for each item it runs:
  1. a plan, approved by a human;
  2. a test-first implementation;
  3. the full `./mvnw verify`;
  4. a commit message, approved by a human.

  Then it stops and reports. It sequences the superpowers and planning-with-files skills. Commits went straight to `main` of the fork.
- [`docs/ROADMAP.md`](docs/ROADMAP.md): the six phases, as delivered. The per-item plans and planning notes stayed local; their decisions are recorded here and in the roadmap.

**What was AI-assisted, and why:** the AI drafted all code, tests and documentation, so the time could go into decisions and review under a tight deadline. A human made or approved every design decision, and changed several of the assistant's proposals:
- snake_case table names instead of quoted camelCase;
- constraints repeated on the JPA entities;
- `entity` and `mapper` packages, with the mapper names;
- the application services as `@Service`;
- `ResponseEntity` in the controller;
- separate test packages;
- descriptions on every API field.

**How each output was verified:**
- **Behaviour was pinned before it could change.** The characterization tests ran against the untouched legacy code. During the interest refactor, a temporary oracle (a verbatim copy of the original algorithm) was compared with the new code over 50,000 seeded random deposits. It was removed once the refactor was proven. The tests were shown to catch deliberately broken calculators.
- **Spikes came before plans.** Every new library (Spring Boot 4, Testcontainers 2, springdoc) was tried in a throwaway copy first, so the plans used real APIs, not remembered ones.
- **Test first.** Every test was seen failing before the code that makes it pass.
- **Gates,** with no exclusions: 100% line and branch coverage, 100% mutation score, the ArchUnit rules and `-Werror`.
- **Probes.** Each ArchUnit rule and the key tests were proven to fail by injecting the bug they guard against, for example:
  - removing `@Transactional` from the adapter;
  - truncating instead of rounding;
  - dropping the JDBC batch size;
  - adding a forbidden dependency.

  Each probe was reverted.
- **Independent expected values.** The desk-check table was computed with a separate replica of the `double` arithmetic.
- **Human review** of every diff and commit message. This caught the assistant's mistakes. For example, one ArchUnit rule (`onlyBeAccessed`) missed class references and was replaced by `onlyHaveDependentClassesThat` once a probe exposed it.
