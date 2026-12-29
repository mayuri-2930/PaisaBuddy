# PaisaBuddy Database Schema

This document describes the current H2 schema and separates implemented Phase 1/2 changes from later planned modules. Existing financial data remains in H2; no MySQL cutover was performed.

## Current persistence configuration

- Default database: file-backed H2 at `./data/paisabuddy`, in MySQL compatibility mode.
- MySQL connector is present, but MySQL is not the default datasource.
- Schema generation: Hibernate `validate`; SQL logging and H2 console are disabled by default.
- Flyway is enabled with additive migrations under `db/migration/h2` (V1 financial integrity and V2 My Money budgets/goal descriptions). The migration baseline is version 0. MySQL migration files/cutover are not included.
- H2 URL: `jdbc:h2:file:./data/paisabuddy;MODE=MySQL;DB_CLOSE_ON_EXIT=FALSE`. When started from `Backend_PB`, the data file is `Backend_PB/data/paisabuddy.mv.db`.
- The tracked `.mv.db` was already modified before Phase 1. It was not migrated by this implementation session. A verified backup copy was captured before migration work; the active file hash later differed, so treat the backup as a point-in-time snapshot and make a new stopped-service backup before migrating the latest active file.

## Current entity model (source-derived)

| Table mapping | Fields inferred from JPA | Relationships and observations |
|---|---|---|
| `users` | `id`, `name`, `email`, `normalized_email`, `password`, `monthly_income DECIMAL(19,2)` | Case-insensitive uniqueness is backed by a normalized-email column; password is `@JsonIgnore` and APIs return DTOs. No opening balance or income-source history exists. |
| `transactions` | `id`, `amount DECIMAL(19,2)`, `category`, `description`, `date`, `type` (`DEBIT`/`CREDIT`), `created_at`, `source_key`, `user_id` | Many transactions to one user. `(user_id,date)` is indexed; nullable unique `source_key` supports idempotent internal credits and reserved payments. |
| `reserved` | `id`, `title`, `amount DECIMAL(19,2)`, `due_date`, `paid_date`, `payment_date`, `status`, `frequency`, `start_date`, `end_date`, `parent_id`, `payment_transaction_id`, `user_id` | Recurrence instances retain the existing scalar `parent_id`. A nullable unique payment link ties an unambiguously matched paid instance to a debit. |
| `goals` | `id`, `title`, optional `description`, `target_amount DECIMAL(19,2)`, `target_date`, `created_at`, `user_id` | Many goals to one user. V2 adds nullable description without changing existing rows. |
| `goal_contribution` | `id`, `amount DECIMAL(19,2)`, `contributed_at`, `goal_id` | Many contribution records to one goal; contribution history remains a distinct savings-allocation table and is included once in spendable calculations. |
| `budgets` | `id`, `user_id`, `month_start`, normalized `category_key`, optional `category_label`, `amount DECIMAL(19,2)`, `created_at`, `updated_at` | V2 table. Unique `(user_id, month_start, category_key)` prevents duplicate monthly overall/category budgets, including case variants. `__OVERALL__` is reserved for an overall budget; API responses expose its category as `null`. |

Additional source artifacts:

- `model/DashboardResponse.java` remains as an unused legacy response shape; its monetary fields now use `BigDecimal`.
- `model/TransactionType.java` defines `EXPENSE` and `RESERVED_PAID` but is not the type enum used by `Transaction` (`DEBIT`, `CREDIT`).

## Current relationship sketch

```mermaid
erDiagram
    USERS ||--o{ TRANSACTIONS : owns
    USERS ||--o{ RESERVED : schedules
    USERS ||--o{ GOALS : saves_toward
    USERS ||--o{ BUDGETS : budgets
    GOALS ||--o{ GOAL_CONTRIBUTION : receives
```

`reserved.parentId` is currently a nullable scalar grouping value, not a JPA-mapped self-referencing foreign key. `reserved.payment_transaction_id` is a nullable unique FK to `transactions.id`.

## Required migration strategy

1. Before migrating the latest active file, stop the backend and create a fresh, independently verified copy. The included backup predates a later file-hash change while the local app remained open.
2. Phase 1 inspected the existing schema and row counts from a backup copy, then applied V1 to a separate copy of that populated backup. Do not treat this as an H2-to-MySQL migration.
3. V1 keeps all five legacy tables and adds decimal precision, required safe constraints, normalized email uniqueness, internal transaction idempotency keys, payment links and indexes. V2 adds the budgets table and nullable goal descriptions. No table/row is dropped.
4. The copy migration converted money columns to `DECIMAL(19,2)` and preserved row counts. The inspected values were cent-precise; no row needed cent rounding.
5. Keep existing IDs, ownership, dates, enum values, password hashes and contribution history. Preserve ambiguous reserved payment rows without guessed transaction links.
6. Migrate to MySQL only after an additive MySQL migration, full data transfer, aggregate comparison, and restore test have been completed.

## Backup and recovery

- Verified point-in-time backup: `Backend_PB/backups/paisabuddy-phase1-before-migrations-20261123.mv.db`.
- SHA-256 at capture: `2d30e5961622543198a507b020f701a2c52f2eebf22c0fafd7445aed1267a09b`. The file opened read-only and matched the source byte-for-byte at capture.
- Backup counts at capture: `users=7`, `transactions=34`, `reserved=39`, `goals=5`, `goal_contribution=5`. Ledger types were `DEBIT=28`, `CREDIT=6`; reservation statuses were `PAID=6`, `PENDING=2`, `UPCOMING=31`.
- Two historical PAID reservations had multiple matching debit candidates. The migration linked four unambiguous payments and left ambiguous rows without a link; no record was removed.
- The active database file later had SHA-256 `f374c0db84b4126207ab6b378a075c726e747c45ed0ddb30c26e716e64a63735`, so do not restore the older backup over it unless intentionally recovering to that earlier point. A fresh backup is required before applying the migration to that latest active state.

To create a current consistent backup, stop the app first, then copy and verify the file:

```bash
cd Backend_PB
cp data/paisabuddy.mv.db backups/paisabuddy-before-phase1-migration.mv.db
shasum -a 256 data/paisabuddy.mv.db backups/paisabuddy-before-phase1-migration.mv.db
cmp data/paisabuddy.mv.db backups/paisabuddy-before-phase1-migration.mv.db
```

`Backend_PB/run-local.sh` now performs a timestamped copy, byte comparison, and SHA-256 report after it stops an existing PaisaBuddy backend and before it starts Spring Boot/Flyway. Start through this script (or `run-dev.sh`) for that pre-start backup step.

## Phase 2 accounting and query model

- `users.monthly_income` remains the recurring salary baseline. Scheduled Salary CREDIT rows are history, and Salary category credits are excluded from additional monthly income to preserve Phase 1 no-double-count behavior. Other manually entered CREDIT records are supplemental income and support date/source filtering and CRUD. Salary baseline changes remain available through the existing profile API; generated salary and reserved-payment records cannot be edited through transaction CRUD.
- Monthly savings rate is `(monthly income - DEBIT expenses - unpaid current-month reservations) / monthly income * 100`. Goal contributions are allocations from this surplus, so they reduce spendable balance but do not count as expenses again.
- Budget usage uses DEBIT records in the selected month. An overall budget measures all monthly expenses. If no overall budget exists, the dashboard's overview aggregates the configured category budgets and their corresponding category spending.
- H2 `V2__my_money_budgets_and_goal_details.sql` adds the unique budget key and nullable goal description. It is tested against an in-memory schema and a separate populated copy; the active file-backed H2 database is not migrated by this implementation session. See `PHASE_2_COMPLETION_REPORT.md` for verification details.

To restore a point-in-time copy, stop the app, first save the current file elsewhere, then copy the selected backup to `data/paisabuddy.mv.db`. Confirm the intended recovery timestamp before replacing anything; restoring an older snapshot discards later writes. Normal shutdown and migration do not delete the backup.

## Planned data additions

The exact normalized design should be reviewed as features are implemented. The following domain tables are needed to satisfy the product requirements while keeping money and ownership server-controlled:

### My Money

- `income_sources` and `income_entries`: source/type, amount, cadence, effective dates and received date. Keep the legacy `users.monthlyIncome` during backfill/compatibility, then retire only after data is reconciled.
- `transactions`: add essential/non-essential flag, recurring-template reference, idempotency key and source reference. Store amounts as DECIMAL, constrain amount positive, index `(user_id, transaction_date)` and support category/date filters.
- `budgets`: user, period, optional category, limit, created/updated timestamps; unique per user/category/period.
- `reserved`: add explicit recurrence-instance identity and a unique paid-transaction/source link so payment conversion cannot create duplicate debits.
- `goals` and `goal_contributions`: add validated status/milestones as needed and ledger/source references to account for contributions exactly once.
- A unified `ledger_entries`/transaction source model should make income, expense and goal transfers reconcile. Avoid simultaneously treating a goal contribution as a hidden spend deduction and a separate ledger debit.

### Advisor and user profile

- `financial_insights`: user, rule code/version, period, message data, severity, generated/read/dismissed times.
- `user_profile_preferences`: only necessary occupation/age range, knowledge level, goals and learning preferences; no unnecessary sensitive identifiers.
- `notification_preferences` and `notifications`: type, scheduled/delivered/read timestamps, payload and idempotency key.

### Learning, quizzes and gamification

- `learning_categories`, `learning_modules`, `learning_lessons`: ordered published content and source/review metadata.
- `lesson_progress`, `learning_bookmarks`: unique `(user_id, lesson_id)` records.
- `quizzes`, `quiz_questions`, `quiz_options`, `quiz_attempts`, `quiz_answers`: do not return correct-answer fields before submission; score on the backend.
- `xp_events`, `achievements`, `user_achievements`, `streak_state`: use a unique reward key so retrying a quiz cannot award XP again.
- Fraud scenarios can use a distinct scenario/content table or the quiz model with a scenario type and separately reviewed educational content.

### Virtual investment simulator

- `simulator_wallets`: user, virtual cash and currency; create exactly once per user.
- `simulator_orders`/`simulator_transactions`: asset, side, quantity, price snapshot, fees if modeled, source timestamp, order status and idempotency key.
- `simulator_holdings` or a rebuildable position ledger: quantity and cost basis.
- `market_assets`, `market_price_snapshots`, `fund_catalog`: every observation must retain provider/source, data label (`SAMPLE`, `HISTORICAL`, `DELAYED`, `LIVE`), currency and as-of time.
- Apply wallet/order updates in a database transaction and prevent negative virtual cash/holdings using server-side checks and appropriate locking/constraints.

### Integrity and privacy constraints

- Every user-owned row needs a non-null user foreign key or an explicitly public content ownership rule.
- Add indexes for user/date and user/status access paths; add unique constraints for email, per-user wallet, recurring instance identity and idempotency keys.
- Use explicit DTOs rather than serializing entities with password or nested owner fields.
- Decide soft-delete/retention behavior before adding cascades. Existing rows must not be deleted as a side effect of schema evolution.
