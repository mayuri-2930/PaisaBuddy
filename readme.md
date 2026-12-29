# PaisaBuddy

PaisaBuddy is a modern personal finance application designed to help users understand their spending habits, plan upcoming expenses, and stay on top of their financial goals.

It combines a React-based frontend with a Spring Boot backend to provide a smooth experience for tracking transactions, managing reserved expenses, contributing to savings goals, and exploring investment ideas.

## ✨ Features

- User authentication and profile management
- Interactive dashboard with spending summaries and recent activity
- Income and expense entry, history filtering, editing and deletion
- Monthly overall and category budgets with server-calculated usage
- Reserved expenses and monthly planning
- Savings goals with descriptions, affordability checks and monthly suggestions
- Backend dashboard trends, category breakdowns and rule-based money insights
- Investment suggestions and finance-learning inspired views
- Responsive UI with a polished, modern experience

## 🛠️ Tech Stack

### Frontend
- React
- Vite
- Tailwind CSS
- React Router
- Chart.js and Lucide icons

### Backend
- Java 17
- Spring Boot 3
- Spring Security
- Spring Data JPA
- JWT authentication
- H2 database for local development (MySQL-ready configuration)

## 📁 Project Structure

- Backend_PB/: Spring Boot REST API and business logic
- Frontend_PB/: React frontend application
- run-dev.sh / stop-dev.sh: helper scripts to start and stop the full app
- API_DOCUMENTATION.md: authenticated API endpoints and accounting rules

## ▶️ Getting Started

### Prerequisites
- Java 17+
- Node.js 18+
- npm

### Run the full app

From the project root:

```bash
export JWT_SECRET="$(openssl rand -base64 32)"
./run-dev.sh
```

Keep the same `JWT_SECRET` between restarts; changing it signs users out. Store a stable secret outside Git for a long-lived local environment. The backend rejects startup when the value is missing or too short.

This will start:
- Frontend: http://127.0.0.1:3000
- Backend: http://127.0.0.1:8081/api

### Run frontend and backend separately

Backend:

```bash
cd Backend_PB
export JWT_SECRET="$(openssl rand -base64 32)"
./run-local.sh
```

Frontend:

```bash
cd Frontend_PB
./run-local.sh
```

### Stop the app

```bash
./stop-dev.sh
```

## 🧪 Local Database

The backend uses the existing file-backed H2 database by default at `Backend_PB/data/paisabuddy.mv.db`. Flyway applies additive H2 migrations on startup and Hibernate validates the resulting schema. Phase 2 adds monthly budgets and optional goal descriptions; it does not drop or reset existing tables. The H2 web console is disabled by default.

`Backend_PB/run-local.sh` creates a timestamped, byte-verified copy before Spring Boot/Flyway starts. A Phase 1 point-in-time copy is at `Backend_PB/backups/paisabuddy-phase1-before-migrations-20261123.mv.db`; backup age and restore steps are documented in [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md). Do not overwrite the active file with that older snapshot unless intentionally recovering to its timestamp.

Phase 2 migration tests run against in-memory or separately copied H2 databases. The implementation does not migrate the active database file. Make a fresh verified backup with the backend stopped before applying migrations to the active file; see [PHASE_2_COMPLETION_REPORT.md](PHASE_2_COMPLETION_REPORT.md) for what was verified.

## 🔐 Configuration

Backend settings are read from environment variables. The key is base64 and must decode to at least 32 random bytes.

| Variable | Default | Purpose |
|---|---|---|
| `JWT_SECRET` | required | Base64 HMAC signing key; do not commit it. |
| `JWT_EXPIRATION_MS` | `86400000` | Token lifetime; minimum 60 seconds. |
| `SERVER_PORT` | `8081` | Backend HTTP port. |
| `CORS_ALLOWED_ORIGINS` | localhost ports 3000 | Comma-separated frontend origins. |
| `SPRING_DATASOURCE_URL` | file-backed H2 URL | Override only when intentionally selecting another DB. |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | `sa` / empty | Local H2 connection settings. |

## 🧪 Verification

```bash
cd Backend_PB
./mvnw test
cd ../Frontend_PB
npm run build
```

The backend tests use a separate in-memory H2 database and do not modify the persisted user database.

## 📌 Notes

- The frontend communicates with the backend through the configured API URL.
- MySQL is not the active database and is not yet data-migration tested. Do not switch the URL to MySQL until an additive MySQL migration and a verified copy/restore procedure are complete.
- Opening balance and prior-period carryover are not represented in the existing accounting schema; dashboard totals therefore use the documented current-month envelope model.
- `monthlyIncome` remains the recurring salary baseline. Other CREDIT entries are supplemental income; generated salary history is excluded from the total to avoid double counting.
- Monthly savings rate is estimated from income less expenses and unpaid reservations. Budget and goal-feasibility figures are educational calculations based on current recorded data.

## 🤝 Contributing

Contributions are welcome. Feel free to open issues or submit pull requests to improve the application.
