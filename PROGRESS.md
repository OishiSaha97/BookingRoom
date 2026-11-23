# PROGRESS.md - CampusBook Basic tracking file

This file is the memory of the project. The AI agent MUST read it before every task and update it after every task.
Never delete old entries. Append to the change log.

Last updated: 2026-11-22
Current step: Step 1 (DONE - waiting for manual test & approval)

## 1. Step status

| Step | Name | Agent status | Manual test (Oishi) | Approved |
|---|---|---|---|---|
| 1 | Setup and authentication | DONE (waiting for test) | - | No |
| 2 | Rooms | NOT STARTED | - | No |
| 3 | Bookings | NOT STARTED | - | No |
| 4 | Admin features | NOT STARTED | - | No |
| 5 | Polish and final | NOT STARTED | - | No |

Agent status values: NOT STARTED, IN PROGRESS, DONE (waiting for test), BLOCKED.
Approved becomes "Yes" only after Oishi writes "Step N approved".

## 2. Feature registry

One row per feature. The agent adds rows when it builds a feature and updates the status after tests.

| ID | Feature | Backend | Frontend | Tables | Automated tests | Status | Last verified |
|---|---|---|---|---|---|---|---|
| F-INFRA-01 | Project setup, config profiles, CI | `application.yml`, `application-local.example.yml`, `application-test.yml`, `OpenApiConfig`, `CorsConfig`, `.github/workflows/ci.yml` | `proxy.conf.json`, `environment.ts`, `LayoutComponent` | - | `AuthIntegrationTest` (health, Swagger, CORS) | DONE | 2026-11-22 |
| F-INFRA-02 | Global exception handler, error codes | `GlobalExceptionHandler`, `ApiError`, `ErrorCode`, custom exceptions | `ErrorMessageService` | - | `ErrorFormatControllerTest` (3 tests) | DONE | 2026-11-22 |
| F-INFRA-03 | Clock bean, opening hours config | `AppProperties`, `ClockConfig` | - | - | `AuthServiceTest`, `JwtServiceTest` | DONE | 2026-11-22 |
| F-AUTH-01 | Register | `POST /api/auth/register` (`AuthController`, `AuthService`) | `RegisterComponent`, `AuthService` | `users` | `AuthServiceTest`, `AuthIntegrationTest` | DONE | 2026-11-22 |
| F-AUTH-02 | Login and JWT | `POST /api/auth/login`, `JwtService`, `JwtAuthFilter` | `LoginComponent`, `AuthService`, `authInterceptor` | `users` | `AuthServiceTest`, `JwtServiceTest`, `AuthIntegrationTest`, `auth.service.spec.ts`, `auth.interceptor.spec.ts` | DONE | 2026-11-22 |
| F-AUTH-03 | Roles, security config, guards | `SecurityConfig`, `RestAuthenticationEntryPoint`, `RestAccessDeniedHandler`, `CustomUserDetailsService` | `authGuard`, `guestGuard`, `roleGuard`, `ForbiddenComponent` | `users.role` | `AuthIntegrationTest`, `auth.guard.spec.ts`, `guest.guard.spec.ts`, `role.guard.spec.ts` | DONE | 2026-11-22 |
| F-AUTH-04 | Profile and password | `GET/PUT /api/users/me`, `PUT /api/users/me/password` (`UserController`, `UserService`) | `ProfileComponent`, `AuthService` | `users` | `UserServiceTest`, `AuthIntegrationTest`, `auth.service.spec.ts` | DONE | 2026-11-22 |
| F-AUTH-05 | Admin seeder | `AdminSeeder` | - | `users` | `AuthIntegrationTest.adminSeeder_createsAdminOnceAndDoesNotDuplicate` | DONE | 2026-11-22 |
| F-ROOM-01 | Room CRUD and activate | /rooms | admin rooms page | rooms | | TODO | - |
| F-ROOM-02 | Room list: search, filter, sort, pages | GET /rooms | room list | rooms | | TODO | - |
| F-FILE-01 | Room photo upload | FileStorageService | upload UI | rooms.photo_filename | | TODO | - |
| F-BOOK-01 | Create booking and rules BR-1..BR-8 | POST /bookings | booking form | bookings | | TODO | - |
| F-BOOK-02 | Overlap check | BookingRepository query | error handling | bookings index | | TODO | - |
| F-BOOK-03 | Availability timeline | /rooms/{id}/availability | timeline | bookings | | TODO | - |
| F-BOOK-04 | My bookings and details | /bookings/my, /bookings/{id} | my bookings | bookings | | TODO | - |
| F-BOOK-05 | Cancel and transitions | PATCH /bookings/{id}/cancel | cancel dialog | bookings | | TODO | - |
| F-DASH-01 | User dashboard | /dashboard/me | dashboard page | - | | TODO | - |
| F-ADM-01 | Approve and reject | /admin/bookings | admin bookings page | bookings | | TODO | - |
| F-ADM-02 | User management | /admin/users | admin users page | users | | TODO | - |
| F-ADM-03 | Admin dashboard | /admin/dashboard | admin dashboard | - | | TODO | - |

Status values: TODO, IN PROGRESS, DONE, BROKEN.

## 3. Dependency map (used for regression checks)

Read as: "if you change X, re-test everything in the right column".

| If you change | Also re-test |
|---|---|
| F-INFRA-02 (error format or codes) | every feature (all error responses and UI error handling) |
| F-INFRA-03 (Clock, opening hours) | F-BOOK-01, F-BOOK-03, F-BOOK-05 |
| F-AUTH-03 (security config, CORS, JWT filter) | every protected endpoint, F-AUTH-01..02, all route guards |
| F-AUTH-02 (token handling, interceptor) | every frontend page |
| users table or User entity | F-AUTH-*, F-ADM-02, F-BOOK-* (ownership) |
| rooms table or Room entity | F-ROOM-*, F-BOOK-*, F-ADM-03 |
| F-FILE-01 (storage, upload path) | F-ROOM-01 photos, room delete |
| bookings table or Booking entity | F-BOOK-*, F-ROOM-01 delete rule, F-DASH-01, F-ADM-* |
| BookingValidator / business rules | F-BOOK-01, F-ADM-01 approve, any future edit feature |
| Status transitions | F-BOOK-05, F-ADM-01, F-DASH-01 counts |
| Overlap query | F-BOOK-02, F-BOOK-03 |
| Entity changes (no Flyway) | existing data in the local database, `data.sql`, all repository tests |

The agent adds new rows when a new feature creates new dependencies.

## 4. Change log (append only, newest at the bottom)

Template:

```
### YYYY-MM-DD - Step N - short title
- Summary:
- Files changed:
- Schema change (entity fields added/removed): yes/no, details
- Impacted existing features checked (IDs):
- Automated tests run: (commands and result)
- Manual test needed: (testing.md section/IDs)
- Result: PASS / FAIL
- Notes:
```

### 2026-11-22 - Step 1 - Project setup, authentication, and CI
- Summary: Scaffolded Spring Boot 3.4.5 (Java 21) backend with Maven Wrapper and Angular 19.2 (Node 22 LTS) standalone frontend with Angular Material; implemented JWT authentication, role-based security, global error handling, Swagger/OpenAPI bearer docs, AdminSeeder, profile & password endpoints, login/register/profile/dashboard/forbidden pages, functional interceptor/guards, GitHub Actions CI, and README.
- Impact note:
  - Files changed: `.gitignore`, `README.md`, `.github/workflows/ci.yml`, `backend/` (pom.xml, Maven Wrapper, config, security, entity, repository, dto, exception, service, controller, resources, tests), `frontend/` (Angular 19 project, core models/services/interceptor/guards, layout shell, auth/profile/dashboard/forbidden pages, Karma unit tests), `PROGRESS.md`.
  - Existing features affected: None (initial Step 1 setup establishing `F-INFRA-01..03`, `F-AUTH-01..05`).
  - Tests added: `AuthServiceTest`, `UserServiceTest`, `JwtServiceTest`, `ErrorFormatControllerTest`, `AuthIntegrationTest`, `auth.service.spec.ts`, `auth.interceptor.spec.ts`, `auth.guard.spec.ts`, `guest.guard.spec.ts`, `role.guard.spec.ts`.
- Schema change (entity fields added/removed): yes — initial `users` table (`id`, `email`, `password_hash`, `full_name`, `role`, `enabled`, `created_at`) created via Hibernate (`ddl-auto=update`). `rooms` and `bookings` tables follow in Steps 2 and 3.
- Impacted existing features checked (IDs): `F-INFRA-01`, `F-INFRA-02`, `F-INFRA-03`, `F-AUTH-01`, `F-AUTH-02`, `F-AUTH-03`, `F-AUTH-04`, `F-AUTH-05`.
- Automated tests run:
  - Backend: `.\mvnw.cmd -B verify` -> PASS (20 tests run, 0 failures, 0 errors, 0 skipped).
  - Frontend: `npm test -- --watch=false --browsers=ChromeHeadless` -> PASS (14 of 14 SUCCESS); `npm run build` -> PASS.
  - Local startup smoke check: Backend `/actuator/health` -> `{"status":"UP"}`, `/swagger-ui/index.html` -> HTTP 200; Frontend `http://localhost:4200` -> HTTP 200.
- Manual test needed: `testing.md` section 1 (S1-01 to S1-22), section 6 (R-01 to R-04, R-15), and section 7 (SEC-01, SEC-02, SEC-06).
- Result: PASS
- Notes: Installed portable Node 22.14.0 LTS into `nvm` directory and included Maven Wrapper 3.3.2 (Maven 3.9.9) in `backend/`. Copy `application-local.example.yml` to `application-local.yml` with your MySQL credentials before running locally with MySQL.

### 2026-11-22 - Step 1 - Switch database from MySQL/JPA to MongoDB Atlas
- Summary: Migrated persistence layer from Spring Data JPA (MySQL/H2) to Spring Data MongoDB (MongoDB Atlas for `local` profile; pure-Java in-memory `mongo-java-server` for automated tests) as requested by Oishi. Updated `User` document (`String` ObjectId, unique `email` index), `UserRepository`, `UserResponse`, `SecurityUser`, `AuthService`, `UserService`, tests, frontend `User.id` type, and `README.md`. Configured gitignored `application-local.yml` with MongoDB Atlas URI.
- Impact note:
  - Files changed: `backend/pom.xml`, `application.yml`, `application-local.example.yml`, `application-test.yml`, `User.java`, `UserRepository.java`, `UserResponse.java`, `SecurityUser.java`, `AuthService.java`, `UserService.java`, `InMemoryMongoTestConfig.java`, `AuthIntegrationTest.java`, `AuthServiceTest.java`, `UserServiceTest.java`, `JwtServiceTest.java`, `frontend/src/app/core/models/auth.model.ts`, `frontend/src/app/core/services/auth.service.spec.ts`, `README.md`, `PROGRESS.md`.
  - Existing features affected: `F-INFRA-01`, `F-AUTH-01`, `F-AUTH-02`, `F-AUTH-03`, `F-AUTH-04`, `F-AUTH-05`.
  - Tests updated: `InMemoryMongoTestConfig`, `AuthIntegrationTest`, `AuthServiceTest`, `UserServiceTest`, `JwtServiceTest`, `auth.service.spec.ts`.
- Schema change (entity fields added/removed): yes — migrated from relational `users` table (Long ID) to MongoDB `users` collection (`String` ObjectId, unique index on `email`, fields `password_hash`, `full_name`, `role`, `enabled`, `created_at`).
- Impacted existing features checked (IDs): `F-INFRA-01`, `F-INFRA-02`, `F-INFRA-03`, `F-AUTH-01`, `F-AUTH-02`, `F-AUTH-03`, `F-AUTH-04`, `F-AUTH-05`.
- Automated tests run:
  - Backend: `.\mvnw.cmd -B verify` -> PASS (20 tests run, 0 failures, 0 errors, 0 skipped).
  - Frontend: `npm test -- --watch=false --browsers=ChromeHeadless` -> PASS (14 of 14 SUCCESS); `npm run build` -> PASS.
- Manual test needed: `testing.md` section 1 (S1-01 to S1-22 adapted for MongoDB `users` collection), section 6 (R-01 to R-04, R-15), section 7 (SEC-01, SEC-02, SEC-06).
- Result: PASS
- Notes: MongoDB Atlas credentials live ONLY in gitignored `backend/src/main/resources/application-local.yml`.

## 5. Manual test log (filled by Oishi)

```
Step N - tested on YYYY-MM-DD
Result: PASS / FAIL
Failed IDs:
Notes:
```

(no entries yet)

## 6. Known issues

| ID | Description | Found in step | Severity | Status |
|---|---|---|---|---|
| (none) | | | | |

## 7. Decisions and assumptions

Record every decision that is not in `requirements.md` (library choices, versions, naming, trade-offs).

| Date | Decision | Reason |
|---|---|---|
| 2026-11-22 | Pinned Spring Boot 3.4.5, Java 21, springdoc-openapi 2.8.6, jjwt 0.12.6, Angular 19.2.10, Angular Material 19.2.15, Node 22.14.0 LTS | Current stable LTS stack with Karma/ChromeHeadless support and pinned versions per `AGENTS.md` Rule 11 |
| 2026-11-22 | Included Maven Wrapper (`mvnw`/`mvnw.cmd`, Maven 3.9.9) in `backend/` | Local machine did not have `mvn` on PATH; wrapper works locally while `mvn -B verify` continues to work in CI |
| 2026-11-22 | Step 1 creates only `users` table (`rooms` in Step 2, `bookings` in Step 3) | Confirmed with developer to follow `AGENTS.md` Step 1 scope strictly (`testing.md` S1-01 lists all three tables cumulatively) |
| 2026-11-22 | Disabled user login returns 403 (`ACCOUNT_DISABLED`); existing token on subsequent request returns 401 (`ACCOUNT_DISABLED`) | Clear message on login form without false session-timeout redirect; 401 on protected calls automatically logs out existing frontend sessions via `authInterceptor` |
| 2026-11-22 | `POST /api/auth/register` returns 201 `UserResponse` (no password); `POST /api/auth/login` returns 200 `AuthResponse` with JWT + `UserResponse` | Separates registration and login cleanly per `FR-AUTH-1`, `FR-AUTH-2`, `S1-06`, `S1-09` |
| 2026-11-22 | Switched database from MySQL/JPA to MongoDB Atlas (`spring-boot-starter-data-mongodb`) with `mongo-java-server` 1.46.0 for tests | Explicitly requested by developer; keeps zero-Docker local/CI automated tests via pure-Java in-memory MongoDB server |

## 8. New feature request template (after Step 5)

```
Feature: <name>
Why: <one sentence>
Impact note (filled by the agent before coding):
  - Touched endpoints/tables/pages:
  - Schema change (no Flyway): yes/no
  - Existing features at risk (from the dependency map):
  - Tests to add/update:
Result after implementation:
  - Regression suite (testing.md section 6): PASS / FAIL
```
