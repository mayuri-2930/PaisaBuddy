# PaisaBuddy Project Audit

**Initial audit:** 2026-11-23  
**Status:** The original Phase 0 findings below describe the initial codebase. Phase 1 and Phase 2 implementation/verification updates are appended at the end.

## Executive summary

PaisaBuddy remains an existing React/Vite frontend and Spring Boot REST backend. Its working registration/login, dashboard, expense and credit entry, reserved bills, savings goals, and client-rendered charts were retained while Phase 1 added DTO-based APIs, ownership checks, decimal money fields, guarded account operations, and an H2 migration.

The application still defaults to its file-backed H2 database; MySQL is not activated or migrated. Hibernate validates the schema and Flyway owns additive H2 changes. No Docker work was done. Dashboard arithmetic retains the current-month envelope model because the database has no opening balance or complete historical income ledger; carryover remains unresolved rather than inferred.

This report verifies code paths by inspection. It does not establish that the project currently compiles, starts, passes tests, or behaves correctly at runtime.

## Repository state and safety

- Root Git repository: branch `main`, tracking `origin/main`.
- Existing working-tree changes detected before the audit:
  - `Backend_PB/data/paisabuddy.mv.db` is modified.
  - `Frontend_PB/README.md` is deleted.
- Both changes were left untouched. The modified H2 file is existing financial data and is tracked by Git; do not reset, replace, or commit it as part of an application checkpoint without first preserving and reviewing the user's changes.
- `Backend_PB/.git` contains a nested, uncommitted Git repository with no commits. The parent repository tracks the backend files directly. This nested metadata is not needed for the root project and should be reviewed before any Git cleanup.
- `Frontend_PB/.env` exists locally and is ignored. Its configured value is the development API URL; keep environment files out of Git and do not copy local values into deployment configuration.
- `Frontend_PB/dist` and `Frontend_PB/node_modules` are present locally but are not source. No code was written into either directory.
- A Git checkpoint could not be created because `.git` metadata is read-only in this workspace. Before Phase 1 persistence changes, a verified H2 copy was created at `Backend_PB/backups/paisabuddy-phase1-before-migrations-20261123.mv.db`; see [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md) for its SHA-256 and recovery steps. The source database was not migrated by the implementation session.

## Architecture inspected

### Frontend

- React 18, Vite 5, JavaScript/JSX, React Router 6, Tailwind CSS 3, Axios, Chart.js and `react-chartjs-2`.
- Routes are `/login`, `/register`, `/`, `/transactions`, `/reserved`, `/investments`, and `/profile`.
- Authentication is guarded in the client. The JWT and a partial user object are stored in `localStorage`.
- API requests use `VITE_API_URL`, defaulting to `http://localhost:8081/api`. Vite's proxy points `/api` to port `8080`, so it does not match the backend's default port `8081`; the checked-in local `.env` currently supplies a direct URL instead.
- The app has reusable cards, inputs, transaction/reserved views, dashboard components, dark-mode state, loading placeholders and some error states.
- Desktop navigation combines a top navigation and sidebar. There is no mobile bottom navigation; the sidebar is hidden below the `md` breakpoint, and the hamburger state does not make the sidebar visible on mobile.

### Backend

- Java 17 and Spring Boot 3.5.11, with Spring Web, Security, Validation, Spring Data JPA, Hibernate, H2 and MySQL JDBC dependencies.
- Layering is present for controllers, services, repositories, models/DTOs and JWT security, but controller request/response handling is inconsistent and entities are often returned directly.
- The configured backend port is `8081`; the root dev script starts the frontend on `3000` and backend on `8081`.
- Phase 0 used Hibernate `update`, SQL logging, and the H2 console. Phase 1 now sets `ddl-auto=validate`, disables SQL/H2-console output by default, and adds Flyway H2 migration `V1`.
- `Backend_PB/package-lock.json` exists without a backend `package.json`; it does not appear to be part of the Java build.

## Feature status

| Area | Code-level status | Evidence and limits |
|---|---|---|
| Registration/login | Partial | Public register/login APIs exist; BCrypt and JWT are used. No refresh-token, password-reset, rate-limit, or profile-fetch session flow. Registration returns a `User` entity. |
| Dashboard | Partial | API aggregates current-month salary, non-salary credits, debit transactions, pending reserved expenses, current-month goal contributions and goal count. Frontend shows spendable balance, spending, reserved amount, goals and recent transactions. No opening balance/carryover, savings rate, formal budget utilization, income history, or persisted insights. |
| Expenses | Partial | Authenticated users can create a transaction and list their transactions. Supports category, description, date and DEBIT/CREDIT types. No edit/delete, search, date filters, pagination, essential classification, recurring expense model, or backend category management. |
| Income | Partial | A single `User.monthlyIncome`, salary-adjustment endpoint, scheduled monthly salary credit, and manual credit endpoints exist. No multi-source income records/history; income updates address a user ID without enforcing ownership. |
| Reserved expenses | Partial | One-time and monthly/quarterly/yearly schedules, pending/upcoming/paid states, fit check, pay and delete APIs exist. Recurring occurrences are generated up to an end date/default year end. Payment is not idempotent, owner-scoped, or tied to a unique source transaction. UI pending totals can include pending entries from future months. |
| Savings goals | Partial | Create/list/contribute, goal progress and contribution history exist. Contributions are stored separately and reflected in dashboard spendable calculations, but the backend does not enforce available funds and no corresponding ledger movement is written. No edit/delete, milestones, feasibility, or goal update API. |
| Charts and spending insights | Partial | Client-side Chart.js category charts and six-month grouping are present. “Budget Health” is a local ratio heuristic, not a backend advisor or actual budget. The dashboard chart separately remaps paid reserved items that are already transactions, which can double-count them. |
| Investment page | Placeholder | Hard-coded suggestion cards, a fixed ₹4,82,900 portfolio value and static allocation are displayed. The “Invest” buttons do not execute an operation; page text labels future scope. This is not a simulator or market-data integration. |
| Profile | Partial | Profile name/email/income are edited locally; income is sent to backend. Name/email changes are not persisted server-side. Notification and theme settings are local UI state. “Premium member” and “Ethereum Ledger Protocol” labels are not backed by product functionality. |
| Learning, quizzes, gamification, fraud academy, virtual wallet, financial-health score, calculators, glossary, notifications | Missing | No corresponding backend packages, entities, endpoints, routes, or persisted features were found. |
| Docker/deployment | Missing | No Dockerfiles, Compose file, Nginx config, `.env.example`, container health checks, or MySQL migration/init setup were found. Existing scripts start local Vite and Spring Boot processes. |

## Phase 0 critical findings (before Phase 1)

### Security and privacy

1. **User records can be read and changed by ID without ownership checks.** `GET /api/users/{id}` returns a `User`; `PUT /api/users/{id}/income` updates any supplied user ID. Both endpoints are authenticated but do not compare the target user to the authenticated principal.
2. **Password hashes can be serialized in API responses.** Registration returns the JPA `User` object, and user endpoints return it directly. Transaction and reserved entities also contain a `User` relation, so direct entity serialization can include user fields. `User.password` has no JSON exclusion annotation or dedicated response DTO.
3. **JWT signing material is a hard-coded literal.** It is weak/static, not configurable, and its 24-hour token lifetime is fixed. The project uses legacy `jjwt:0.9.1`.
4. **Sensitive values are printed to standard output.** The JWT filter logs the full `Authorization` header, email, authentication state and exception text.
5. **CORS allows every origin.** `SecurityConfig` uses `allowedOrigins("*")` rather than a configurable allowlist.
6. **JWT is stored in browser `localStorage`.** This increases exposure if an XSS flaw is introduced. There is no refresh-token or revocation mechanism.
7. No request rate limiting, normalized API error contract, password-change flow, or method-level role/ownership policy was found.

### Financial correctness and integrity

1. **All monetary persistence and calculations use `Double`.** This includes users, transactions, reserved amounts, goals and goal contributions. Financial values must move to `BigDecimal` with a deliberate, data-preserving decimal migration.
2. **Transaction validation can be bypassed.** Requests bind directly to a JPA entity. The debit endpoint accepts a caller-provided `type`; a CREDIT can avoid the spendable check. Negative and missing values are not consistently rejected at the API boundary. This can corrupt balances.
3. **Paying a reserved item more than once creates duplicate debit transactions.** `markAsPaid(id)` does not check current status, does not enforce user ownership, and always inserts another debit transaction.
4. **Reserved pay/delete operations are not user-scoped.** Authenticated users can submit another user's reserved ID to those operations.
5. **Goal contribution affordability is only checked in the browser.** The contribution service checks goal ownership and positive amount but does not check funds. It records a contribution without a transaction/ledger movement. A direct API caller can create contributions larger than the user's spendable balance.
6. **Balance is a current-month reconstruction, not a ledger balance.** `monthlyIncome` is added as a fresh base every month; older income/expenses and opening balances are not carried forward. Updating monthly income also changes the current-month base retroactively.
7. **Monthly salary scheduling has no idempotency guard.** A repeated scheduler execution or multiple app instances can create duplicate salary credits for the same month.
8. **Reserved totals differ by screen.** Dashboard calculation scopes pending items to the current month, but the Reserved page totals every PENDING item from the full returned list.
9. The dashboard recent-transaction chart combines current-month transactions with paid reserved records. A paid reserved record already has a DEBIT transaction, so the chart can count it twice.
10. The charts and “Monthly Spending” grouping do not consistently filter to DEBIT transactions. CREDIT income records can appear as spending/category totals.

### Duplication and architecture

- Current-month spendable arithmetic is implemented separately in `DashboardService.getDashboard`, `DashboardService.getSpendable`, and `ReservedService.fitsCurrentMonthSpendable`; the copies can drift.
- `DashboardResponse` exists in both `model` and `dto` packages, with different fields; the DTO is used by the dashboard API.
- Reserved-title-to-category mapping is duplicated in `ReservedService` and the dashboard's `RecentTransactions` component, with different category labels/rules.
- `TransactionType` is unused and disagrees with `Transaction.Type` (`EXPENSE`/`RESERVED_PAID` versus `DEBIT`/`CREDIT`).
- Contribution totals are loaded across all rows with `findAll()` and filtered in Java. Transaction lists are also loaded unpaged and sorted in memory; these paths will not scale well as user history grows.

## Data model and migration assessment

The JPA model currently describes `users`, `transactions`, `reserved`, `goals`, and `goal_contribution`; see [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md). Relationships are mostly `ManyToOne` and are not configured with explicit cascade/delete policy. The database file is present and modified in the worktree.

Phase 0 did not inspect the physical schema. Phase 1 inspected the verified H2 backup without reading personal record values; current counts, constraints, and discovered payment-history ambiguity are recorded in [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md).

Before changing persistence:

- Preserve the current H2 file and the current deleted README state.
- Take a separately verified backup and record schema/table counts without dumping private financial rows.
- Inspect existing H2 metadata and test a copy-based H2-to-MySQL migration.
- Keep source tables and rows; use additive migrations, compatibility columns/views or a tested backfill. Do not drop or rename a table until data counts and application behavior are verified.
- Establish Flyway migrations and an explicit MySQL schema before making MySQL the canonical Docker database.

## Phase 0 testing and runtime evidence

- `Backend_PB/src/test/java/com/paisabuddy/backend/TransactionTest.java` is fully commented out; no active test methods were found.
- The frontend package has `dev`, `build`, and `preview` scripts but no test script or declared frontend test framework.
- No build, tests, service startup, database query, browser check, or API request was executed during the original audit. Phase 1 test/build results are recorded in [PHASE_1_COMPLETION_REPORT.md](PHASE_1_COMPLETION_REPORT.md).
- Original findings above are pre-Phase 1 code findings, not current runtime claims.

## Recommended implementation order

See [IMPLEMENTATION_ROADMAP.md](IMPLEMENTATION_ROADMAP.md). Start with a data-safe baseline and security/accounting foundations, then improve the existing money flows before adding the advisor, learning, quiz/gamification, fraud, simulator, calculators, profile/notifications, integration polish, and Docker deployment.

## Files to modify in later phases

Likely existing code touched first:

- Backend: `Backend_PB/pom.xml`, `src/main/resources/application.properties`, `controller/*`, `service/*`, `model/*`, `repository/*`, `security/*`, and `src/test/*`.
- Frontend: `Frontend_PB/src/App.jsx`, `contexts/AuthContext.jsx`, `services/*`, current dashboard/transaction/reserved/goal/profile pages, navigation components, and design styles.
- Repository/deployment: root `readme.md` (currently lowercase), Dockerfiles, `docker-compose.yml`, Nginx config, `.dockerignore`, `.env.example`, and root `.gitignore`.
- New feature packages and frontend routes/components should be added in their feature phases, not generated as a replacement app.

## Phase 1 audit update

| Area | Updated status | Verification |
|---|---|---|
| Authentication | Registration/login use validated DTOs; passwords remain BCrypt hashes and are absent from responses; JWT secret is required from `JWT_SECRET`; token signature and expiry are checked. | MockMvc integration coverage in `Phase1FinancialSecurityIntegrationTest`. |
| Ownership | Private APIs resolve the account from the JWT principal. Compatibility ID routes check ownership and return 403 for another user's record. | Integration tests exercise profile, goal, and reserved ownership boundaries and transaction list isolation. |
| Money | Monetary entities/DTOs/calculations use `BigDecimal` and `DECIMAL(19,2)`; API inputs enforce positive values and cent precision. | API tests cover negative, sub-cent, insufficient debit and contribution values; populated-copy migration retained all five table counts. |
| Reserved bills | New payment operations lock account/reservation, use a unique source key and payment link, and return an already-paid row without adding another debit. Ambiguous historical rows are not backfilled. | Repeated-payment and dashboard reconciliation tests; populated migration linked only four unambiguous historical pairs. |
| Goal contributions | Server checks positive amount and available spendable balance inside a transaction; contributions remain their existing separate savings allocation/history, not a second debit transaction. | Integration tests cover over-balance rejection, successful contribution history and dashboard allocation. |
| Dashboard/UI | One backend financial calculation service provides dashboard and spendable totals. Reserved month summary and debit charts exclude future reservations and credits; duplicate paid-reserved chart entries were removed. | API integration tests and successful Vite production build. |
| Persistence | H2 remains the active local store. Flyway `V1` was applied and Hibernate validated a temporary copy of the verified populated backup; the five existing table counts stayed at 7/34/39/5/5. The source database file was not migrated by the implementation session. | Successful migration and entity validation on `/private/tmp/paisabuddy-phase1-populated-verify`; details are in the completion report. |

Still unresolved: prior-period carryover/opening balance and historical income cannot be reconstructed from the current monthly-income model; no MySQL cutover, rate limiting, refresh-token/revocation flow, or full transaction CRUD/pagination was implemented in Phase 1. See the completion report for exact build/test output and follow-up order.

## Phase 2 audit update — My Money

| Area | Updated status | Verification and limits |
|---|---|---|
| Income and expenses | User-created CREDIT and DEBIT entries support type/category/date/search filters, edit and delete. Expense edits cannot worsen the current-month envelope beyond available funds. System salary and paid-reservation entries are protected. | Integration tests cover credit update/delete, filtering, ownership, expense affordability and invalid values. Salary remains a recurring `monthlyIncome` profile baseline; CREDITs categorized `Salary` remain excluded from additional income for Phase 1 compatibility. |
| Budgets | Monthly overall and category budgets upsert by user/month/category; table uniqueness prevents duplicates. Responses include spent, remaining, utilization and overspent. | API integration tests cover repeat upsert, category/overall calculations, dashboard totals and user isolation. Month history is retrieved by selecting a month. |
| Dashboard | Backend returns monthly income, expenses, unpaid reservations, available/spendable amounts, savings rate and budget metrics. Analytics include category totals, six-month expense trends, goal progress and recent transactions. | Values are backend calculated. Historical trends show expenses only because the current schema cannot reconstruct historical monthly salary accurately. |
| Reserved expenses | Existing recurring generation and payment history remain. UI exposes overdue status and a dedicated overdue view. Current-month reservation calculations include unpaid due records even if a stale status remains `UPCOMING`; payment remains transactional and idempotent. | Integration tests cover recurrence generation and Phase 1 repeated payment. No new reserved-expense schema was required. |
| Savings goals | Optional descriptions, contribution history, progress, suggested monthly amount and a current-surplus feasibility estimate are returned. Server affordability validation remains authoritative. | Integration tests cover descriptions, contribution affordability and history. Feasibility is an estimate based on current recorded monthly surplus, not a promise. |
| My Money insights | Backend produces rule-based budget, category increase, savings-rate, upcoming-payment and goal-progress observations. | API tests exercise upcoming-payment insight. Other rules are deterministic and computed on request; insights are not persisted. |
| Persistence | H2 V2 adds budgets, a budget uniqueness constraint, query indexes and nullable goal descriptions. The active file-backed H2 database was not migrated. | Migration/entity validation ran on isolated H2 schemas/copies; see `PHASE_2_COMPLETION_REPORT.md` for exact copy/hash/count evidence. |

Still unresolved: source-level free-text categories are not stored in a dedicated taxonomy; transaction history has no pagination; recurring salary and supplemental income do not yet have a unified income-source ledger; historical salary and opening-balance carryover cannot be reconstructed; MySQL cutover and browser automation remain future work.
