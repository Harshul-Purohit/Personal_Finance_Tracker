# Personal Finance Tracker

A full-stack personal finance management application built with **React (Vite + Tailwind CSS)**, **Java Spring Boot (Maven)**, and **MongoDB Atlas**.

---

## Current Status

- **Phase 0 – Planning and Project Setup**: Project structure, frontend wireframe, Spring Boot Maven scaffold, environment templates, and setup documentation.

---

## Tech Stack

### Frontend
- React + Vite (JavaScript)
- Tailwind CSS
- React Router
- Axios
- Lucide React
- Recharts *(Phase 7)*

### Backend
- Java + Spring Boot (Maven)
- Spring Web
- Spring Data MongoDB (MongoDB Atlas)
- Bean Validation (`spring-boot-starter-validation`)
- Spring Security & JWT *(Phase 2)*
- Spring Boot Test (JUnit 5 & Mockito)

---

## Project Structure

```text
Personal_Finance_Tracker/
├── frontend/
│   ├── src/
│   │   ├── components/      # Reusable UI & layout components
│   │   ├── pages/           # Route-level pages and views
│   │   ├── context/         # React Context providers (Auth in Phase 3)
│   │   ├── services/        # Axios HTTP client and API modules
│   │   ├── hooks/           # Custom React hooks
│   │   └── utils/           # Formatting and helper utilities
│   ├── .env.example
│   ├── index.html
│   ├── package.json
│   └── vite.config.js
│
├── backend/
│   ├── src/
│   │   ├── main/java/com/personalfinance/tracker/
│   │   ├── main/resources/
│   │   └── test/java/com/personalfinance/tracker/
│   ├── docs/
│   │   ├── index.md
│   │   └── phase-reports/
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd
│   └── .mvn/
│
├── .env.example
├── .gitignore
└── README.md
```

---

## Prerequisites

- **Java JDK 21+** (verified with JDK 25)
- **Node.js 18+** and **npm**
- **MongoDB Atlas** cluster (or local MongoDB for development)
- **Maven** (or use the included Maven Wrapper `mvnw` / `mvnw.cmd`)

---

## Environment Setup

Never hardcode database credentials, secrets, or passwords in source files.

1. Copy the root environment template:
   ```bash
   cp .env.example .env
   ```
2. Copy the frontend environment template:
   ```bash
   cp frontend/.env.example frontend/.env
   ```
3. Update `.env` with your MongoDB Atlas URI:
   ```env
   MONGODB_URI=mongodb+srv://<db_username>:<db_password>@<cluster-host>/personal_finance_tracker?retryWrites=true&w=majority
   MONGODB_DATABASE=personal_finance_tracker
   SERVER_PORT=8080
   SPRING_PROFILES_ACTIVE=dev
   CORS_ALLOWED_ORIGINS=http://localhost:5173
   ```

---

## Running Locally

### 1. Frontend
```bash
cd frontend
npm install
npm run dev
```
The frontend dev server runs at `http://localhost:5173`.

To build for production:
```bash
cd frontend
npm run build
```

### 2. Backend
Ensure `MONGODB_URI` (or `.env` variables exported to your shell) is set, then run:
```bash
cd backend
./mvnw spring-boot:run
```
On Windows PowerShell:
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

To run backend tests:
```powershell
cd backend
.\mvnw.cmd test
```

---

## Documentation

Phase-by-phase learning reports and architecture notes are tracked in [`backend/docs/index.md`](backend/docs/index.md) and stored in `backend/docs/phase-reports/`.
