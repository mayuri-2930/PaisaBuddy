# 💰 PaisaBuddy

<div align="center">

### Smart Personal Finance & Expense Management Platform

*A full-stack fintech application that helps young earners manage expenses, plan future spending, achieve savings goals, and build better financial habits.*

![React](https://img.shields.io/badge/Frontend-React-61DAFB?style=for-the-badge&logo=react)
![Spring Boot](https://img.shields.io/badge/Backend-Spring%20Boot-6DB33F?style=for-the-badge&logo=springboot)
![Java](https://img.shields.io/badge/Java-17-orange?style=for-the-badge)
![MySQL](https://img.shields.io/badge/Database-MySQL-blue?style=for-the-badge)
![JWT](https://img.shields.io/badge/Auth-JWT-yellow?style=for-the-badge)

</div>

---

# 📖 Overview

PaisaBuddy is a modern fintech web application built using **React**, **Spring Boot**, and **MySQL**.

The application is designed for **students and young professionals (18–25 years)** to help them develop healthy financial habits by tracking expenses, managing reserved expenses, planning savings goals, and visualizing spending patterns.

Unlike a traditional expense tracker, PaisaBuddy focuses on improving financial awareness through planning and intelligent insights.

---

# 🎯 Problem Statement

Managing personal finances is difficult for first-time earners.

Common problems include:

- Poor expense tracking
- Unplanned spending
- No savings discipline
- Missing future payments
- Lack of financial awareness

PaisaBuddy solves these problems by helping users monitor, organize, and plan their finances from a single dashboard.

---

# ✨ Features

## ✅ Implemented

- User Registration
- User Login (JWT Authentication)
- Profile Management
- Monthly Income Setup
- Add Transactions
- Transaction History
- Category-wise Transactions
- Dashboard Overview
- Remaining Balance
- Reserved Expenses
- Goal Savings
- Expense Analytics
- Chart.js Visualizations
- Responsive UI

---

## 🚧 Under Development

- Google OAuth2 Login
- Rule-Based Financial Advisor
- Financial Health Score
- Investment Suggestions
- Predictive Spending Analysis
- Docker Support
- CI/CD Pipeline
- Kubernetes Deployment

---

# 🛠 Tech Stack

## Frontend

- React
- React Router
- Axios
- Chart.js
- CSS / Tailwind CSS

## Backend

- Java 17
- Spring Boot
- Spring Security
- Spring Data JPA
- JWT Authentication

## Database

- MySQL
- Hibernate (JPA)

## DevOps (Upcoming)

- Docker
- GitHub Actions
- Kubernetes

---

# 🏗 Architecture

```
React Frontend
       │
 REST APIs (HTTP)
       │
Spring Boot Backend
       │
Business Logic
       │
Spring Data JPA
       │
     MySQL
```

---

# 🚀 Getting Started

## Prerequisites

Install the following software:

- Java 17+
- Maven
- Node.js
- npm
- MySQL
- Git

Verify installations:

```bash
java --version
mvn -version
node -v
npm -v
git --version
```

---

# 📥 Clone Repository

```bash
git clone https://github.com/your-username/PaisaBuddy.git
cd PaisaBuddy
```

---

# 📂 Project Structure

```
PaisaBuddy
│
├── backend
│   ├── src
│   ├── pom.xml
│   └── ...
│
├── frontend
│   ├── src
│   ├── public
│   ├── package.json
│   └── ...
│
└── README.md
```

---

# ⚙ Backend Setup

Move into backend folder

```bash
cd backend
```

Install dependencies

```bash
mvn clean install
```

or

```bash
./mvnw clean install
```

---

# 🗄 MySQL Setup

Login

```bash
mysql -u root -p
```

Create database

```sql
CREATE DATABASE paisabuddy;
```

Exit

```sql
EXIT;
```

---

# ⚙ Configure Backend

Update your `application.properties`

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/paisabuddy
spring.datasource.username=root
spring.datasource.password=your_password

spring.jpa.hibernate.ddl-auto=update

jwt.secret=your_secret_key
```

---

# ▶ Run Backend

```bash
mvn spring-boot:run
```

Backend runs at

```
http://localhost:8080
```

---

# 💻 Frontend Setup

Open another terminal

```bash
cd frontend
```

Install dependencies

```bash
npm install
```

Create `.env`

```env
VITE_API_BASE_URL=http://localhost:8080
```

Run frontend

```bash
npm run dev
```

Frontend runs at

```
http://localhost:5173
```

---

# ✅ Running the Project

### Terminal 1

```bash
cd backend
mvn spring-boot:run
```

### Terminal 2

```bash
cd frontend
npm install
npm run dev
```

Open your browser

```
http://localhost:5173
```

If both servers are running successfully, PaisaBuddy is ready to use.

---