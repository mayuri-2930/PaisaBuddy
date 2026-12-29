# PaisaBuddy Phase 1 Completion Report

**Phase:** Security, data integrity and financial foundation  
**Completed:** 2026-11-23  
**Scope:** Existing H2-backed React/Spring Boot application. No MySQL cutover or Docker work was performed.

## Changes made

- Replaced entity responses with request/response DTOs for authentication, users, transactions, reserved expenses and goals. Password hashes are excluded from responses.
- Moved JWT signing material and expiry to environment configuration. JWT secrets must be Base64-encoded with at least 32 bytes of key material. Signature and expiration are validated. CORS is allowlisted through configuration; SQL logging and the H2 console are disabled by default.
- Added normalized email handling, request validation, structured API errors, and ownership checks based on the authenticated Spring Security principal. Existing compatibility routes only permit the authenticated user's own ID.
- Converted persisted monetary fields and financial arithmetic to `BigDecimal`, with `DECIMAL(19,2)` schema precision and positive, cent-precision API validation.
- Centralized the existing monthly-envelope arithmetic in `FinancialCalculationService`. Preserved the existing rule that `monthlyIncome` is the base and `Salary` credits are excluded from additional income to avoid double counting. Other CREDIT entries remain income entries, matching the existing model.
- Made reserved-expense payment transactional and idempotent, linking the resulting debit to the reservation. Repeated payment requests do not create another debit. Historical payment links are backfilled only where the match is unambiguous. Paid history is protected from deletion.
- Added transactional goal contributions with server-side balance checks and validation. Goal contributions remain a separate savings allocation/history and are included once in the spendable calculation.
- Added salary-credit idempotency and same-user financial write locking. Updated relevant frontend flows to surface API errors, handle expired sessions, prevent repeated submissions, use backend financial values, and avoid double counting paid reserved expenses in charts.
- Added Flyway H2 migration `V1__financial_integrity.sql`, configured Hibernate for schema validation, and kept the existing file-backed H2 setup as the default.

## Files modified and added

- **Documentation:** `PROJECT_AUDIT.md`, `IMPLEMENTATION_ROADMAP.md`, `DATABASE_SCHEMA.md`, `API_DOCUMENTATION.md`, `readme.md`; this report is new.
- **Backend configuration and persistence:** `Backend_PB/pom.xml`, `Backend_PB/src/main/resources/application.properties`, `Backend_PB/src/main/resources/db/migration/h2/V1__financial_integrity.sql`, H2 entities, repositories, and `Backend_PB/run-local.sh`.
- **Backend API and business logic:** authentication, dashboard, user, transaction, reserved-expense and goal controllers/services; JWT filter/service and Spring Security configuration; new DTOs, `ApiExceptionHandler`, and `FinancialCalculationService`.
- **Backend tests:** `Phase1FinancialSecurityIntegrationTest`, `Phase1MigrationValidationTest`, and test-profile configuration under `Backend_PB/src/test`.
- **Frontend:** API error handling and auth services; login/register/profile forms; transaction and reserved-expense screens/components; dashboard transaction chart; `index.css`.
- **Local configuration:** root `run-dev.sh` and `.gitignore`.

The working tree also contains the pre-existing modification to `Backend_PB/data/paisabuddy.mv.db` and deletion of `Frontend_PB/README.md`; these were already present before Phase 1 and were not intentionally edited or reset. A Git checkpoint could not be created because the repository's `.git` metadata is read-only in this workspace.

## Database changes and safety

- The configured database remains H2 at `Backend_PB/data/paisabuddy.mv.db` when launched from `Backend_PB`. No H2-to-MySQL transfer was attempted.
- A verified point-in-time backup is at `Backend_PB/backups/paisabuddy-phase1-before-migrations-20261123.mv.db` (SHA-256 `2d30e5961622543198a507b020f701a2c52f2eebf22c0fafd7445aed1267a09b`). It was byte-compared with the source at capture and opened read-only for schema/count inspection.
- At capture, the backup contained 7 users, 34 transactions, 39 reserved expenses, 5 goals and 5 goal-contribution rows. Transaction types were 28 DEBIT and 6 CREDIT; reservation statuses were 6 PAID, 2 PENDING and 31 UPCOMING. Required fields were populated and inspected monetary values were cent-precise.
- The source database file later had SHA-256 `f374c0db84b4126207ab6b378a075c726e747c45ed0ddb30c26e716e64a63735`, which differs from the backup. The source was not used as the target of the migration, tests, or build commands. Migration and schema validation ran against a separate populated temporary copy, which retained the five table counts above. Four unambiguous historical paid-reservation links were created; two ambiguous paid reservations were left unlinked.
- The V1 migration is additive: it retains legacy tables and rows, changes money columns to `DECIMAL(19,2)`, adds email normalization/uniqueness, safe checks/indexes, transaction idempotency keys, and nullable unique reserved-payment links. It does not drop tables or user data.

### Backup recovery procedure

1. Stop the PaisaBuddy backend and confirm no process has the H2 file open. Do not overwrite the active database while it is running.
2. Preserve the current database file separately before any recovery attempt. The verified backup represents the snapshot captured at the SHA-256 above, not necessarily the later active file.
3. To inspect or validate the backup, copy it to a temporary path and open that copy read-only. Do not use the original backup as a migration target.
4. To intentionally restore that snapshot, close the application, retain the current file under a distinct recovery name, copy the backup into a separate staging path, verify its SHA-256, and only then place the verified staged copy at the configured H2 path. Start the application and verify expected users and financial aggregates before resuming normal writes.

`Backend_PB/run-local.sh` now makes and byte-verifies a timestamped backup before starting the backend. The newest active database should still be backed up while the backend is stopped before any future schema migration or restore.

## Security issues fixed

- Removed the hard-coded JWT secret and required external key configuration.
- Enforced JWT signature and expiration checks and removed sensitive token/header logging.
- Prevented password hashes and nested owner entities from being returned through the covered APIs.
- Replaced user-supplied ownership decisions with the authenticated principal for private operations; foreign existing IDs return `403`, while absent records return `404`.
- Added validated DTOs and normalized email uniqueness; configured CORS explicitly and disabled the H2 console by default.

Remaining security work includes refresh-token/revocation, endpoint rate limiting/account lockout, password-change/reset, and reviewing the browser's existing `localStorage` token storage strategy.

## Accounting issues fixed and remaining model limits

- Prevented reserved-payment duplicates and prevented a paid reservation from being deducted once as a pending reserve and again as its debit. The paid operation is atomic and retry-safe.
- Prevented unaffordable goal contributions and invalid, negative, or sub-cent API money values. Goal balance/history writes are transactional.
- Centralized current-month dashboard totals and made charts use expense debits without re-adding paid reservations.
- Credit entries were not reinterpreted: the existing model records `DEBIT` and `CREDIT`; dashboard income adds non-`Salary` credits to the user's `monthlyIncome` base. The Salary category is excluded to avoid double-counting the existing base.
- The app still has no opening-balance field or complete historical income ledger. Therefore `spendable` remains a current-month envelope and does not include prior-period carryover. Monthly income changes can affect the current envelope. This is documented in `API_DOCUMENTATION.md` and remains a product/accounting decision for a later phase.
- Goal contributions remain savings allocations in a separate history table, not ledger debits. The calculation counts them once. A unified ledger or transfer model remains future work.

## Tests and builds executed

| Command/check | Actual result |
|---|---|
| `cd Backend_PB && ./mvnw -q test` | Passed: 8 tests total; 0 failures, 0 errors, 0 skipped. Seven security/financial API integration tests and one migration validation test. |
| `cd Backend_PB && ./mvnw -q -DskipTests package` | Passed. |
| Flyway migration and Hibernate schema validation on a separate populated H2 copy | Passed. Five legacy table counts remained 7/34/39/5/5; four safe reservation payment links were added. |
| Read-only H2 inspection of the migrated copy | Passed; row counts, ledger types, reservation statuses, required fields and link counts were checked. |
| `cd Frontend_PB && npm run build` | Passed. Vite reported an outdated Browserslist database and a JavaScript chunk above 500 KB; these are warnings, not build failures. |
| `bash -n run-dev.sh Backend_PB/run-local.sh` | Passed. |
| `git diff --check` | Passed. |

The H2 migration test emitted a non-fatal Flyway compatibility warning because H2 2.3.232 is newer than Flyway 9.22.3's tested maximum of 2.2.220. Migration and schema validation did pass in the executed checks. A direct standalone HTTP server launch could not bind a socket in the sandbox (`SocketException: Operation not permitted`); API behavior was exercised through the passing Spring test suite instead.

No browser automation or frontend test suite exists in the repository, so route behavior and mobile rendering were not verified in a real browser. No Docker build/start checks were run because Dockerization is explicitly out of scope for this phase.

## Remaining issues and next steps

1. Before migrating the active H2 file, stop the application, make a fresh verified backup of that exact file, and compare its users and financial aggregates against the intended migration copy. The included backup is older than the current file hash.
2. Review the historical source database's pre-existing working-tree change and the pre-existing frontend README deletion before committing; do not reset either as cleanup.
3. Resolve the opening-balance/carryover policy and decide whether goal contributions should remain allocation history or become explicit ledger transfers.
4. Add a MySQL migration and data-transfer verification only after the H2 state and migration strategy are signed off. Continue to use H2 locally until that cutover is tested.
5. Add browser-level frontend tests and, in the deployment phase, Docker Compose build, health, connectivity and persistence verification.
6. Consider upgrading Flyway to a version tested against the project's H2 version, then rerun migrations on copies before changing dependencies.

Phases 2–10 remain unimplemented by design. No advisor, learning academy, quiz, fraud challenge, investment simulator, calculator module or Docker deployment was added in Phase 1.
