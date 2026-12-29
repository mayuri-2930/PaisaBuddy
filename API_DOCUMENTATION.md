# PaisaBuddy API — Phase 2

This documents the current source API after Phase 2. Private endpoints require a valid Bearer JWT. The authenticated user's email is resolved to a database user by the JWT filter; private request DTOs do not accept an owner ID.

```http
Authorization: Bearer <JWT>
Content-Type: application/json
```

The backend defaults to `http://localhost:8081`; the frontend API prefix defaults to `http://localhost:8081/api` or `VITE_API_URL`.

## Common errors

Errors use this shape:

```json
{
  "timestamp": "2026-11-23T08:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "errors": { "amount": "must be greater than or equal to 0.01" }
}
```

Relevant statuses: `400` invalid input, `401` absent/invalid/expired authentication or invalid login, `403` another user's existing resource, `404` missing resource, and `409` duplicate or financial conflict. Unexpected errors return a generic `500` message without database or secret details.

Money values are JSON numbers backed by Java `BigDecimal`, constrained to positive amounts with at most two decimal places where applicable.

## Authentication

### `POST /api/auth/register` — public

```json
{
  "name": "Asha",
  "email": "asha@example.in",
  "password": "example-password",
  "monthlyIncome": 25000.00
}
```

`monthlyIncome` may be omitted (defaults to zero). Returns `201` and `{ "id", "name", "email", "monthlyIncome" }`. Password hashes are never included. Duplicate email returns `409`.

### `POST /api/auth/login` — public

```json
{ "email": "asha@example.in", "password": "example-password" }
```

Returns `200` with `{ "token": "<JWT>", "user": { "id", "name", "email", "monthlyIncome" } }`. Wrong email/password returns the same `401` response. JWT signing secret is supplied with base64 `JWT_SECRET`; expiry defaults to 24 hours and is configurable with `JWT_EXPIRATION_MS`.

## Dashboard and financial model

### `GET /api/dashboard`

Returns the existing fields plus `monthlyIncome`, `availableBalance`, `monthlySavings`, `savingsRatePercent`, `budgetAllocated`, `budgetSpent`, `budgetRemaining`, `budgetUsagePercent`, `hasBudget` and `budgetOverspent`.

The existing accounting model is preserved and centralized in `FinancialCalculationService`:

- `totalBalance`/`monthlyIncome` = the user's recurring `monthlyIncome` salary baseline plus current-month supplemental CREDIT rows, excluding category `Salary` because recurring salary is already represented by the profile baseline.
- `totalSpent` = current-month DEBIT rows.
- `totalReserved` = all unpaid reservations due in the current month; a stale status label cannot cause a due bill to disappear from this calculation.
- `goalSaved` = goal contributions made in the current month. Contributions remain a separate savings allocation/history, not an additional debit transaction.
- `availableBalance` = monthly income less actual expenses; `monthlySavings` = available balance less unpaid current-month reservations. `savingsRatePercent` = monthly savings divided by monthly income, or zero when income is zero. Goal allocations are not counted as expenses in this rate.
- `spendable` = `max(totalBalance - totalSpent - totalReserved - goalSaved, 0)`.
- When an overall budget exists, dashboard usage compares all current-month DEBITs to it. Otherwise it aggregates category budget allocations and spending.

This remains a current-month envelope, not an all-time bank balance: the schema has no opening-balance field or complete historical income ledger, so prior-period carryover is not included. That unresolved rule is documented instead of inferred.

### `GET /api/dashboard/analytics`

Returns backend-computed `categoryExpenses`, six `monthlyTrends` entries (`month`, `expenses`), `goalProgress`, five `recentTransactions`, and current-month `budgets`. The trend contains expense totals only because the legacy schema cannot reliably reconstruct prior-month salary baselines.

### `GET /api/dashboard/insights`

Returns rule-generated My Money observations for overspent budgets, category spending increases of at least 50% compared with the previous month, savings rate below 10%, unpaid bills due within seven days, and goals between 75% and 100%. Results are computed on request, not stored. These educational rules are not financial advice.

## Transactions and credits

### `GET /api/transaction?type=DEBIT&category=Food&from=2026-11-01&to=2026-11-30&search=lunch`

Returns the authenticated user's transaction DTOs, newest first. All filters are optional; category matching is case-insensitive and search checks description/category. Responses include `id`, `amount`, `category`, `description`, `date`, `type`, and `createdAt`; they do not serialize the owner entity. `from` must not be after `to`.

### `POST /api/transaction`

Creates an expense DEBIT. The caller cannot set the type or owner.

```json
{ "amount": 420.50, "category": "Food & Beverages", "description": "Lunch", "date": "2026-11-23" }
```

Returns `201`. Amounts must be positive and cent-precise. The backend serializes same-user financial writes with a user row lock and returns `409` when an expense exceeds spendable balance.

### `POST /api/transaction/credit`

Creates a CREDIT entry for the authenticated user:

```json
{ "amount": 1500.00, "category": "Freelance", "description": "Design work", "date": "2026-11-23" }
```

Returns `201`. The recurring salary baseline is edited through the existing profile income API. Other CREDITs are supplemental income sources (for example Freelance, Business, Internship or Other). The `Salary` category remains excluded from supplemental income to prevent double counting the salary baseline.

### `PUT /api/transaction/{id}`

Updates an owned, user-created DEBIT or non-Salary CREDIT using `{ "amount", "category", "description", "date" }`; the existing DEBIT/CREDIT type is retained. Editing an expense cannot increase current-month spending beyond the available envelope. System-generated salary and reserved-payment transactions return `409`.

### `DELETE /api/transaction/{id}`

Deletes an owned, user-created DEBIT or non-Salary CREDIT and returns `204`. System-generated salary/reserved-payment entries return `409`; a foreign ID returns `403`, and a missing ID returns `404`.

## Monthly budgets

### `GET /api/budgets?month=2026-11`

Returns the authenticated user's budgets for the selected month (defaults to the current month), including amount, actual DEBIT spending, remaining amount, usage percentage and overspent status. A null category is the overall budget.

### `PUT /api/budgets`

Creates or updates a budget keyed by authenticated user, `month` (`yyyy-MM`) and case-insensitive `category`. Omit or pass null/blank `category` for an overall limit. Repeating the same request key updates the existing record, and the database unique constraint prevents duplicate rows.

```json
{ "month": "2026-11", "category": "Food", "amount": "6000.00" }
```

### `DELETE /api/budgets/{id}`

Deletes an owned budget. Foreign IDs return `403`; missing IDs return `404`.

## Reserved expenses

### `GET /api/reserved`

Returns only the authenticated user's reserved-expense DTOs, ordered by due date.

### `POST /api/reserved/check`

Accepts the same validated fields as a reservation and returns `{ "fits": true|false }` using the centralized spendable calculation. This is a fit check for the existing UI warning; adding a bill remains possible when the user chooses to record an unaffordable commitment.

### `POST /api/reserved?deferToNextMonth=false`

Creates one-time or recurring reservations and returns `201` with the created DTO list. Fields: `title`, `amount`, optional `frequency` (`ONE_TIME`, `MONTHLY`, `QUARTERLY`, `YEARLY`), optional `dueDate`, `paymentDate`, `startDate`, `endDate`. If a recurring end date is omitted, instances are generated through year end. `deferToNextMonth=true` shifts the one-time due date or recurrence start.

### `PUT /api/reserved/{id}/pay`

Records a payment and returns the reserved DTO with status `PAID`. The operation locks the user and reservation, writes a DEBIT transaction with a unique source key, links it to the reservation, and commits both changes together. Repeating the request returns the paid row without another debit. A current-month pending reservation moves from reserved total to spent total, so the dashboard does not deduct it twice. Paid history cannot be deleted (`409`).

### `DELETE /api/reserved/{id}`

Deletes an unpaid reservation and its unpaid generated children, returns `204`. Paid rows and groups containing paid instances are retained (`409`). Foreign existing IDs return `403`; absent IDs return `404`.

## Goals

### `GET /api/goals`

Returns summaries for the authenticated user's goals, including optional description, target, saved total, remaining amount, progress percent, contribution history, suggested monthly contribution and a feasibility estimate. Feasibility compares the required monthly contribution with current monthly surplus before goal allocations; it is an estimate, not a guarantee.

### `POST /api/goals`

```json
{ "title": "Emergency fund", "description": "Three months of essentials", "targetAmount": 50000.00, "targetDate": "2027-11-23" }
```

Returns `201`. The authenticated user is assigned server-side.

### `POST /api/goals/{goalId}/contribute`

```json
{ "amount": 1000.00 }
```

Returns the updated goal summary. Contributions are rejected with `400` if invalid and `409` if they exceed the authenticated user's current spendable amount. The user and goal are locked and the contribution is persisted transactionally; its contribution history is the dashboard savings-allocation source. A foreign goal returns `403`.

## User and income operations

### `GET /api/users/me`

Returns the current user's DTO without a password hash.

### `GET /api/users/{id}`

Compatibility route; succeeds only for the authenticated user's own ID, otherwise `403`.

### `PUT /api/users/me`

Updates `name` and `monthlyIncome` using `{ "name": "Asha", "monthlyIncome": 26000.00 }`. When income increases, the existing behavior records the difference as a `Salary` CREDIT; decreases adjust the current monthly-income base. Returns a user DTO.

### `PUT /api/users/me/income`

Accepts a JSON decimal number, e.g. `26000.00`, and updates the authenticated user's monthly-income base. The compatibility route `PUT /api/users/{id}/income` applies the same update only after checking ID ownership.

### `POST /api/users/credit`

Compatibility credit endpoint accepting the same `CreditRequest` as `/api/transaction/credit`.

## Current API limits

- Transaction pagination is not implemented. Search and date/category/type filtering are available.
- No refresh-token/revocation, password-change, account lockout/rate limit, or public API schema is implemented.
- The separate Smart Advisor, learning academy, quizzes, fraud academy, simulator, calculator and notifications APIs remain future phases. Phase 2's My Money insights are rule-based and computed on request.
- H2 remains the configured database. MySQL schema/data migration has not been implemented or verified.
