# PaisaBuddy 2.0 Implementation Roadmap

This roadmap preserves the existing React/Spring Boot application and stages changes so existing user data and working flows remain reviewable. It is based on the Phase 0 audit in [PROJECT_AUDIT.md](PROJECT_AUDIT.md).

## Working rules

- Before Phase 1 code changes, preserve the modified H2 database, record the existing working-tree changes, and create a safe checkpoint that does not accidentally include the user's database edit or deleted `Frontend_PB/README.md`.
- Make schema changes additive and migration-backed. Test migration and rollback/restore using a copy of the database before touching the user's only data file.
- At the start of each phase, inspect only the relevant existing implementation, list affected files, API changes and schema changes, and keep the current application operational.
- At the end of each phase, run relevant backend/frontend builds and tests, exercise affected APIs, check previous flows, update docs, and report changed files and unresolved items. Record actual results only; do not mark an unrun check as passed.
- Use request DTOs, validation, authenticated-user ownership, service-layer business rules and explicit API responses for new endpoints. Never use frontend validation as the integrity boundary.

## Phase 0 — Audit and plan (complete)

Deliverables: [PROJECT_AUDIT.md](PROJECT_AUDIT.md), [IMPLEMENTATION_ROADMAP.md](IMPLEMENTATION_ROADMAP.md), [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md), and [API_DOCUMENTATION.md](API_DOCUMENTATION.md).

The audit is source-based. It did not run builds/tests or inspect private H2 rows. The current Git changes and local database were preserved.

## Phase 1 — Secure money foundations (implemented; see completion report)

**Inspect first:** auth/security, user endpoints, transaction/reserved/goal services, dashboard formulas, current forms and existing H2 schema.

**Completed scope:**

1. Create and verify an H2 backup; inspect physical schema and counts; test the H2 migration against a separate populated copy. The active source DB was not migrated by the implementation session; its later file hash differs from the captured backup, so make a fresh stopped-service backup before migrating it.
2. Convert monetary fields and calculations to `BigDecimal`/`DECIMAL(19,2)` and add validated request/response DTOs.
3. Derive the current user from JWT/Spring Security, enforce ownership, return consistent 401/403 errors, and keep password hashes out of responses.
4. Externalize JWT settings, verify signature and expiration, make CORS configurable, disable H2 console and SQL logging by default.
5. Centralize the existing current-month envelope calculation. Preserve the existing rule that monthly income is the base and `Salary` credit rows do not count again; do not infer carryover absent an opening-balance/history model.
6. Make reserved payment idempotent and transactional; backfill only unambiguous payment links. Make savings contributions transactional and enforce available-balance checks.
7. Update relevant frontend forms for backend errors/expired sessions/duplicate submissions, remove chart double counts, and scope reserved summary figures to the current month.
8. Add integration tests and an H2 Flyway migration; verify builds and data counts on the populated test copy.

**Likely files:** existing backend `model`, `controller`, `service`, `repository`, `security`, configuration and tests; current React money pages and API services; Flyway migration files.

**Exit criteria:** verified in the Phase 1 report for the tested backup copy and API suite. Prior-period carryover, a normalized income-source ledger, and a unified ledger model remain future work and are not represented as implemented.

## Phase 2 — Complete My Money module (implemented; see completion report)

**Inspect first:** existing dashboard and Chart.js views, CREDIT/DEBIT transaction meaning, reserved-expense flow, savings goals, H2/Flyway configuration, and current filters/forms.

**Completed scope:**

1. Keep `monthlyIncome` as the recurring salary baseline and supplemental non-Salary CREDITs as additional income; do not double count generated Salary history.
2. Add authenticated transaction search/filtering by type, category, date range and description; add edit/delete for user-managed transactions while protecting system-generated salary/reserved-payment history and checking edited expense affordability.
3. Add monthly overall/category budgets with a database unique key per user/month/category, upsert behavior, spending/remaining/usage calculations and overspend status.
4. Add optional savings-goal descriptions, server-computed monthly contribution suggestions and current-surplus feasibility estimates. Keep contribution affordability authoritative on the backend.
5. Expand the backend dashboard with income, expense, reservation, available/spendable, savings-rate and budget totals. Add backend analytics for category expenses, six-month trends, recent transactions and goal progress.
6. Add computed rule-based My Money insights for budget overspend, category spikes, low savings rate, upcoming bills and near-complete goals.
7. Update the existing dashboard and My Money screen with responsive charts, income entry, filters, transaction actions, budget management, goal detail and useful empty/error states.
8. Add the additive H2 V2 migration and verify it against isolated schemas/copies. Do not run a migration against the active H2 file without a fresh stopped-service backup and documented recovery plan.

**Files:** current backend transaction/dashboard/goal APIs and services; new `Budget` entity/repository/service/controller and analytics/insight DTOs/services; H2 V2 migration; dashboard and transaction frontend pages/components/services; API, schema, audit and completion documentation.

**Accounting definitions:** savings rate is `(income - expenses - unpaid current-month reservations) / income`; goal contributions are allocations out of that surplus. An overall budget wins for dashboard utilization; otherwise category budgets are aggregated. Monthly figures remain an envelope and exclude prior-period carryover.

**Exit criteria:** backend tests/package and frontend build results are recorded in `PHASE_2_COMPLETION_REPORT.md`. The active database is not migrated in this phase run; no Docker work is performed.

## Phase 3 — Rule-based Smart Advisor

Add `FinancialInsightService`, `SpendingAnalysisService`, `RecommendationRuleEngine`, and `GoalFeasibilityService`. Persist dated insights with rule identifiers and dismiss/read state. Use actual budgets and historical periods; clearly label educational estimates. Add `/api/advisor/insights` and relevant frontend route/cards.

**Exit criteria:** deterministic rules cover overspending, month comparison, savings rate, emergency fund and goal feasibility; tests cover thresholds and missing history; no recommendation is phrased as a guaranteed return.

## Phase 4 — Learning academy

Add normalized learning categories, modules, lessons, bookmarks and progress. Provide beginner-friendly Indian examples and cite reviewed RBI, SEBI, NPCI and Income Tax Department resources in content metadata. Add content and progress APIs and responsive Learn routes. Keep lesson text out of giant JSX components.

**Exit criteria:** content is served by backend APIs; progress/bookmarks are private and persistent; seeded examples have source and review metadata.

## Phase 5 — Quizzes and gamification

Add quiz definitions/questions/options, attempts/answers, XP event ledger, streaks, levels and achievements. Return choices without correct-answer markers; score and explain on the server. Use unique reward keys/transactions to prevent duplicate XP on retakes. Add optional leaderboard only after privacy rules are decided.

**Exit criteria:** backend owns answer evaluation; attempts persist; retries are supported without double rewards; badges and streaks derive from auditable events.

## Phase 6 — Fraud Awareness Academy

Model educational scenarios, choices, warning signs, explanations, difficulty and attempts. Reuse the safe quiz engine where possible. Keep scenarios simulated and avoid real scam URLs, credential requests or OTP collection. Track progress and award fraud badges through the gamification ledger.

**Exit criteria:** complete scenario-to-score flow works through API and frontend; content and explanations are reviewed as educational simulations.

## Phase 7 — Virtual investment simulator

Add per-user virtual wallets initialized to ₹1,00,000, cash/holding/order ledger, assets, mutual-fund education data, simulated NAV/price observations, SIP projections and portfolio valuation. All trade validation and cash changes run transactionally in backend services. Attach source, status (sample/historical/delayed/live) and timestamp to every market value. Configure a licensed provider only when credentials and terms are supplied; otherwise use explicitly labelled demonstration history, never “live” prices.

**Exit criteria:** buys/sells/redemptions cannot produce negative cash or holdings; orders are auditable and idempotent; portfolio totals reconcile; simulation disclaimers and data labels are visible.

## Phase 8 — Health score, calculators and glossary

Implement documented educational scoring factors and calculator services for SIP, compound/simple interest, FD/RD, EMI, goal savings, emergency funds and basic tax estimates. Date/version tax assumptions and link to official sources. Add searchable glossary content and tests for edge cases/rounding.

**Exit criteria:** calculations use decimal-safe arithmetic where currency is involved; score formula is transparent; tax examples are clearly estimates with reviewed effective dates.

## Phase 9 — Profile and notifications

Persist only necessary profile preferences and age/occupation ranges. Add secure password management, notification preferences and notification records for bills, budgets, goals, learning and weekly summaries. Start with in-app notifications; schedule delivery only after opt-in preferences are persisted.

**Exit criteria:** profile and notification data are private, validated and editable; users can control reminders; no unnecessary sensitive fields are collected.

## Phase 10 — Integration, UI/UX and regression

Unify navigation around Dashboard, My Money, Smart Advisor, Learn, Invest, Fraud Academy and Profile. Add mobile bottom navigation and desktop navigation without breaking old URLs. Refine loading/empty/error/success states, accessible form labels, responsive charts and confirmation dialogs. Remove or relabel all static investment demo numbers. Run end-to-end user flows and authorization/data-isolation checks.

**Exit criteria:** all requested flows work on mobile and desktop; no dead buttons, fake portfolio values or mock API fallback are mistaken for real functionality; regression suite and API checks are recorded.

## Phase 11 — Docker and final delivery

Add multi-stage frontend/backend Dockerfiles, Nginx SPA fallback and `/api` proxy, MySQL service with named persistent volume, health checks, backend readiness/retry, restart policies, environment template, and ignore files. Add Flyway migration startup. Document setup, logs, status, stop behavior and safe MySQL volume backup/restore. Build and start Compose and verify frontend, backend, MySQL, persistence after restart and an end-to-end user flow.

**Exit criteria:** `docker compose up --build -d`, `logs`, `ps` and `down` work as documented; data persists after restart; database deletion is never part of routine stop commands; actual image/health/API results are recorded in `FINAL_DELIVERY_REPORT.md`.
