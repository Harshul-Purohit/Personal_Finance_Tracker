# Personal Finance Tracker

A full-stack personal finance management application built with **React**, **Java Spring Boot**, and **MongoDB**. It enables users to record income and expenses, categorize transactions, monitor financial summaries, and manage monthly budgets.

---

## Live Demo

- **Frontend (Vercel):** https://personal-finance-tracker-swart-one.vercel.app
- **Backend Health (Render):** https://personal-finance-tracker-o185.onrender.com/api/health

*(Note: The Render free instance sleeps after inactivity; the initial request may take ~30–50 seconds to wake up.)*

---

## Screenshots

### Dashboard
![Dashboard](docs/screenshots/dashboard.png)

### Transactions
![Transactions](docs/screenshots/transactions.png)

### Budgets
![Budgets](docs/screenshots/budgets.png)

### Sign In
![Login Page](docs/screenshots/login.png)

---

## Tech Stack

- **Frontend**: React, Vite, JavaScript, Tailwind CSS, React Router, Axios, Recharts
- **Backend**: Java 21+, Spring Boot, Maven, Spring Web, Spring Data MongoDB, Jakarta Validation, Spring Security & JWT
- **Database**: MongoDB Atlas
- **Testing**: JUnit 5, Mockito, Spring Boot MockMvc

---

## Architecture

```text
React Frontend (Vite)  ──▶  Axios / REST API  ──▶  Spring Boot Backend  ──▶  MongoDB
```

- **`frontend/`**: UI components, pages, React Context state, Axios API services, and formatting utilities.
- **`backend/`**: Layered Spring Boot architecture (`config`, `controller`, `service`, `repository`, `model`, `dto`, `exception`, `util`) using `BigDecimal` for monetary accuracy and environment-based configuration.

---

## Prerequisites

- Java JDK 21+
- Node.js 18+ and npm
- MongoDB Atlas cluster (or local MongoDB)

---

## Environment Setup

Copy the template files and set your own values locally (never commit `.env` files):

```bash
cp .env.example .env
cp frontend/.env.example frontend/.env
```

Key environment variables:
- `MONGODB_URI` — MongoDB connection string (`mongodb+srv://<username>:<password>@<cluster-host>/<db>`)
- `MONGODB_DATABASE` — Database name
- `JWT_SECRET` — HMAC-SHA256 signing secret (minimum 32 characters; required for backend startup)
- `JWT_EXPIRATION_MS` — JWT expiration duration in milliseconds (default: `86400000`)
- `SERVER_PORT` — Backend port (default: `8080`)
- `CORS_ALLOWED_ORIGINS` — Allowed frontend origin (default: `http://localhost:5173`)
- `VITE_API_BASE_URL` — Backend API URL for the frontend (default: `http://localhost:8080/api`)

---

## Running Locally

### Frontend
```bash
cd frontend
npm install
npm run dev
```

### Backend
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Run tests:
```powershell
# Backend tests
cd backend
.\mvnw.cmd test

# Frontend tests and production build
cd frontend
npm test
npm run build
```

---

## Deployment

### Backend (Render — Docker)
- **Root Directory:** `backend`
- **Language / Runtime:** `Docker` (uses [backend/Dockerfile](backend/Dockerfile))
- **Health Check Path:** `/api/health`
- **Environment Variables:** `MONGODB_URI`, `MONGODB_DATABASE`, `JWT_SECRET`, `JWT_EXPIRATION_MS`, `CORS_ALLOWED_ORIGINS`, `SPRING_PROFILES_ACTIVE=prod`

### Frontend (Vercel)
- **Root Directory:** `frontend` (includes [frontend/vercel.json](frontend/vercel.json) for SPA client-side routing)
- **Build Command:** `npm run build` (`Output Directory`: `dist`)
- **Environment Variables:** `VITE_API_BASE_URL` pointing to your Render backend `/api` URL

---

## Documentation

Technical architecture notes and learning reports are available in [`backend/docs/index.md`](backend/docs/index.md).
