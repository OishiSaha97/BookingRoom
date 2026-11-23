# CampusBook Basic

A room booking system where students find a free room, book a time slot, and an admin approves the request.

**No Docker and no Flyway** — the Spring Boot backend (connected to MongoDB Atlas) and the Angular frontend run directly on your machine.

## Tech Stack

- **Backend**: Java 21, Spring Boot 3.4.5, Spring Web, Spring Security (JWT + BCrypt), Spring Data MongoDB, Bean Validation, springdoc-openapi
- **Database**: MongoDB Atlas (`campusbook` database); in-memory `mongo-java-server` for automated tests
- **Frontend**: Angular 19.2, standalone components, Angular Material, Reactive Forms (Node 22 LTS)
- **CI**: GitHub Actions (`.github/workflows/ci.yml`)

## Prerequisites

- Java 21 (`JAVA_HOME` pointing to JDK 21)
- Maven 3.9+ (or use the included Maven Wrapper `./mvnw` / `.\mvnw.cmd`)
- Node.js 22 LTS (`nvm use 22.14.0` if using nvm)
- A MongoDB Atlas cluster (or local MongoDB instance)

## How to Run Locally

### 1. Configure local backend secrets

Copy `backend/src/main/resources/application-local.example.yml` to `backend/src/main/resources/application-local.yml` (ignored by Git) and fill in:
- your MongoDB connection URI (`spring.data.mongodb.uri`)
- a random JWT secret (at least 32 characters)
- initial admin email and password

### 2. Start the backend (port 8080)

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
# On Windows PowerShell:
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
# (Or replace ./mvnw with mvn if Maven is installed globally)
```

Useful backend URLs:
- Health check: http://localhost:8080/actuator/health
- Swagger UI: http://localhost:8080/swagger-ui.html

### 3. Start the frontend (port 4200)

```bash
cd frontend
npm install
npm start
```

Open http://localhost:4200 (`proxy.conf.json` forwards `/api` requests to `http://localhost:8080`).

## Running Automated Tests

Backend (uses in-memory MongoDB server, no live database required):
```bash
cd backend
./mvnw -B verify
# or: mvn -B verify
```

Frontend:
```bash
cd frontend
npm ci
npm test -- --watch=false --browsers=ChromeHeadless
npm run build
```

## Notes on Database & Auth (Basic Version)

- Collections and unique indexes are managed automatically by Spring Data MongoDB (`auto-index-creation: true`).
- JWT access tokens are stored in `localStorage` and valid for 2 hours without refresh tokens.
