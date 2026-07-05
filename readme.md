# PaisaBuddy

PaisaBuddy is a modern personal finance application designed to help users understand their spending habits, plan upcoming expenses, and stay on top of their financial goals.

It combines a React-based frontend with a Spring Boot backend to provide a smooth experience for tracking transactions, managing reserved expenses, contributing to savings goals, and exploring investment ideas.

## ✨ Features

- User authentication and profile management
- Interactive dashboard with spending summaries and recent activity
- Transaction tracking for income and expenses
- Reserved expenses and monthly planning
- Goal-based savings tracking with contribution flow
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

## ▶️ Getting Started

### Prerequisites
- Java 17+
- Node.js 18+
- npm

### Run the full app

From the project root:

```bash
./run-dev.sh
```

This will start:
- Frontend: http://127.0.0.1:3000
- Backend: http://127.0.0.1:8081/api

### Run frontend and backend separately

Backend:

```bash
cd Backend_PB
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

The backend uses an embedded H2 database by default for local development. You can access the H2 console at:

- http://127.0.0.1:8081/h2-console

## 📌 Notes

- The frontend communicates with the backend through the configured API URL.
- If you want to switch to MySQL, update the database settings in Backend_PB/src/main/resources/application.properties.

## 🤝 Contributing

Contributions are welcome. Feel free to open issues or submit pull requests to improve the application.

