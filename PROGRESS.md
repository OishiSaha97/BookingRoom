# PROGRESS.md - CampusBook Basic tracking file

This file is the memory of the project. The AI agent MUST read it before every task and update it after every task.
Never delete old entries. Append to the change log.

Last updated: 2026-11-30
Current step: Step 5 (DONE - waiting for manual test)

## 1. Step status

| Step | Name | Agent status | Manual test (Oishi) | Approved |
|---|---|---|---|---|
| 1 | Setup and authentication | DONE | PASS (approved) | Yes |
| 2 | Rooms | DONE (waiting for test) | - | No |
| 3 | Bookings | DONE (waiting for test) | - | No |
| 4 | Admin features | DONE (waiting for test) | - | No |
| 5 | Polish and final | DONE (waiting for test) | - | No |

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
| F-ROOM-01 | Room CRUD and activate | `RoomController`, `RoomService`, `RoomSeeder` | `AdminRoomsComponent`, `RoomService` | `rooms` | `RoomServiceTest`, `RoomIntegrationTest`, `room.service.spec.ts` | DONE | 2026-11-30 |
| F-ROOM-02 | Room list: search, filter, sort, pages | `GET /api/rooms` (`RoomSpecifications`) | `RoomListComponent`, `RoomDetailComponent` | `rooms` | `RoomServiceTest`, `RoomIntegrationTest`, `room.service.spec.ts` | DONE | 2026-11-30 |
| F-FILE-01 | Room photo upload | `FileStorageService`, `RoomController` | `PhotoUploadDialogComponent` | `rooms.photo_filename` | `RoomServiceTest`, `RoomIntegrationTest` | DONE | 2026-11-30 |
| F-BOOK-01 | Create booking and rules BR-1..BR-8 | `POST /api/bookings` (`BookingController`, `BookingService`, `BookingValidator`) | `RoomDetailComponent`, `BookingService` | `bookings` | `BookingValidatorTest`, `BookingServiceTest`, `BookingAndAdminIntegrationTest`, `booking.service.spec.ts` | DONE | 2026-11-30 |
| F-BOOK-02 | Overlap check | `BookingRepository.findOverlappingBookings` | Error handling | `bookings` | `BookingValidatorTest`, `BookingAndAdminIntegrationTest` | DONE | 2026-11-30 |
| F-BOOK-03 | Availability timeline | `GET /api/rooms/{id}/availability` | `BookingTimelineComponent` | `bookings` | `BookingService`, `BookingTimelineComponent` | DONE | 2026-11-30 |
| F-BOOK-04 | My bookings and details | `GET /api/bookings/my`, `/api/bookings/{id}` | `MyBookingsComponent` | `bookings` | `BookingServiceTest`, `my-bookings.component.spec.ts` | DONE | 2026-11-30 |
| F-BOOK-05 | Cancel and transitions | `PATCH /api/bookings/{id}/cancel` | `MyBookingsComponent` | `bookings` | `BookingValidatorTest`, `BookingAndAdminIntegrationTest`, `booking.service.spec.ts` | DONE | 2026-11-30 |
| F-DASH-01 | User dashboard | `GET /api/dashboard/me` | `DashboardComponent` | - | `BookingService` | DONE | 2026-11-30 |
| F-ADM-01 | Approve and reject | `AdminBookingController` (`/api/admin/bookings`) | `AdminBookingsComponent` | `bookings` | `BookingServiceTest`, `BookingAndAdminIntegrationTest`, `admin.service.spec.ts`, `admin-bookings.component.spec.ts` | DONE | 2026-11-30 |
| F-ADM-02 | User management | `AdminUserController`, `AdminUserService` (`/api/admin/users`) | `AdminUsersComponent` | `users` | `AdminUserServiceTest`, `BookingAndAdminIntegrationTest`, `admin.service.spec.ts` | DONE | 2026-11-30 |
| F-ADM-03 | Admin dashboard | `GET /api/admin/dashboard` | `AdminDashboardComponent` | - | `BookingService` | DONE | 2026-11-30 |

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

### 2026-11-30 - Steps 2-5 - Stabilized build, completed tests, JaCoCo, 404 page, CI & docs
- Summary: Fixed `RoomServiceTest` constructor mismatch; fixed frontend import paths, missing SCSS stylesheets, and component/template mismatches; added backend unit & integration tests for booking business rules (BR-1..BR-11), admin approve/reject/user-disable, and room deletion conflict; added JaCoCo plugin (>=60% service line coverage); added `NotFoundComponent` (404) and frontend unit tests; updated CI workflow artifacts and `README.md`.
- Impact note:
  - Files changed: `backend/pom.xml`, `RoomServiceTest.java`, `BookingValidatorTest.java`, `BookingServiceTest.java`, `AdminUserServiceTest.java`, `BookingAndAdminIntegrationTest.java`, `frontend/src/app/app.routes.ts`, `frontend/src/app/core/models/booking.model.ts`, `frontend/src/app/models/user.model.ts`, `frontend/src/app/core/services/admin.service.ts`, `my-bookings.component.{ts,scss,spec.ts}`, `admin-bookings.component.{ts,html,scss,spec.ts}`, `admin-dashboard.component.{ts,html,scss}`, `admin-users.component.{ts,scss}`, `not-found.component.ts`, `booking.service.spec.ts`, `admin.service.spec.ts`, `.github/workflows/ci.yml`, `README.md`, `PROGRESS.md`.
  - Existing features affected: `F-ROOM-01..02`, `F-FILE-01`, `F-BOOK-01..05`, `F-DASH-01`, `F-ADM-01..03`.
- Schema change (entity fields added/removed): no.
- Impacted existing features checked (IDs): `F-INFRA-01..03`, `F-AUTH-01..05`, `F-ROOM-01..02`, `F-FILE-01`, `F-BOOK-01..05`, `F-DASH-01`, `F-ADM-01..03`.
- Automated tests run:
  - Backend: `.\mvnw.cmd -B verify` -> PASS (55 tests run, 0 failures, 0 errors, 0 skipped; JaCoCo service line coverage >= 60% check passed).
  - Frontend: `npm test -- --watch=false --browsers=ChromeHeadless` -> PASS (28 of 28 SUCCESS); `npm run build` -> PASS (0 errors, 0 warnings).
- Manual test needed: `testing.md` sections 2-7 (Rooms, Bookings, Admin, Polish, Regression suite, Security).
- Result: PASS
- Notes: Automated backend integration tests (`mongo-java-server`) and Karma `ChromeHeadless` require running outside the restricted sandbox on Windows.

### 2026-12-05 - Render Docker deployment configuration
- Summary: Updated `AGENTS.md` to allow Docker for Render deployment, configured `server.port: ${PORT:8080}` in `application.yml`, added `backend/Dockerfile`, `backend/.dockerignore`, `render.yaml` Blueprint (backend Docker web service + frontend static site with `/api/*` and SPA rewrites), and Render deployment instructions in `README.md`.
- Impact note:
  - Files changed: `AGENTS.md`, `backend/src/main/resources/application.yml`, `backend/Dockerfile`, `backend/.dockerignore`, `render.yaml`, `README.md`, `PROGRESS.md`.
  - Existing features affected: `F-INFRA-01` (configuration/deployment).
- Schema change (entity fields added/removed): no.
- Impacted existing features checked (IDs): `F-INFRA-01..03`, `F-AUTH-01..05`, `F-ROOM-01..02`, `F-BOOK-01..05`, `F-ADM-01..03`.
- Automated tests run:
  - Backend: `.\mvnw.cmd -B verify` -> PASS (55 tests run, 0 failures, 0 errors, 0 skipped).
- Manual test needed: Deploy via Render Blueprint (`render.yaml`) and verify `/actuator/health` and UI login/booking flows.
- Result: PASS
- Notes: Docker is not run locally in the sandbox; Render builds `backend/Dockerfile` on deploy.

### 2026-12-07 - Security-question Forgot Password with 15m reset token and 1h ban
- Summary: Added security-question password recovery without an email server. Users pick at least 2 (up to 5) security questions from a 20-question safe list or write custom questions during registration. Forgot Password fetches the user's questions in random order, verifies an answer to issue a 15-minute one-time reset token, and enforces a 1-hour ban after 5 failed attempts within 5 minutes.
- Impact note:
  - Files changed: `User.java`, `SecurityQuestionEntry.java`, `RegisterRequest.java`, `ForgotPasswordQuestionRequest.java`, `VerifySecurityAnswerRequest.java`, `ResetPasswordRequest.java`, `SecurityQuestionResponse.java`, `ResetTokenResponse.java`, `ErrorCode.java`, `TooManyRequestsException.java`, `GlobalExceptionHandler.java`, `SecurityConfig.java`, `AuthService.java`, `AuthController.java`, `AuthServiceTest.java`, `AuthIntegrationTest.java`, `auth.model.ts`, `auth.service.ts`, `error-message.service.ts`, `register.component.{ts,html}`, `forgot-password.component.{ts,html}`, `login.component.html`, `app.routes.ts`, `auth.service.spec.ts`, `PROGRESS.md`.
  - Existing features affected: `F-AUTH-01` (Register), `F-AUTH-02` (Login), `F-AUTH-03` (SecurityConfig), `F-INFRA-02` (ErrorCode/GlobalExceptionHandler).
- Schema change (entity fields added/removed): yes — added optional `security_questions`, `reset_attempt_window_start`, `reset_attempt_count`, `reset_banned_until`, `reset_token_hash`, `reset_token_expires_at` fields on `users` MongoDB documents (backward compatible with existing users).
- Impacted existing features checked (IDs): `F-INFRA-01..03`, `F-AUTH-01..05`.
- Automated tests run:
  - Backend: `.\mvnw.cmd -B verify` -> PASS (59 tests run, 0 failures, 0 errors, 0 skipped; JaCoCo check passed).
  - Frontend: `npm run build` -> PASS; `npm test -- --watch=false --browsers=ChromeHeadless` -> PASS (29 of 29 SUCCESS).
- Manual test needed: Register with >= 2 security questions, test Forgot Password (random order, wrong-answer 1-hour ban after 5 failures in 5 minutes, valid reset -> login).
- Result: PASS
- Notes: Push changes to GitHub (`git push origin main`) so Render automatically redeploys both services.

### 2026-12-09 - UI & Auth Fixes (Eye toggles, Confirm Password, Pagination, Forgot-Password 401)
- Summary: Added show/hide password eye buttons on all password inputs (Login, Register, Forgot Password, Profile); added Confirm Password with mismatch validation on Register; kept `MatPaginator` mounted across loading states on all 5 paginated views (Rooms, Admin Rooms, Admin Bookings, Admin Users, My Bookings); fixed `authInterceptor` redirecting to `/login` on `401` from `/api/auth/forgot-password/**` so wrong answers stay on the page and show an alert/ban message.
- Impact note:
  - Files changed: `auth.interceptor.ts`, `auth.interceptor.spec.ts`, `login.component.{ts,html}`, `register.component.{ts,html}`, `forgot-password.component.{ts,html}`, `profile.component.{ts,html}`, `room-list.component.{ts,html}`, `admin-rooms.component.html`, `admin-bookings.component.html`, `admin-users.component.html`, `my-bookings.component.html`, `PROGRESS.md`.
  - Existing features affected: `F-AUTH-01`, `F-AUTH-02`, `F-AUTH-04`, `F-ROOM-01..02`, `F-BOOK-04`, `F-ADM-01..02`.
- Schema change (entity fields added/removed): no.
- Impacted existing features checked (IDs): `F-AUTH-01..04`, `F-ROOM-01..02`, `F-BOOK-04`, `F-ADM-01..02`.
- Automated tests run:
  - Frontend: `npm run build` -> PASS; `npm test -- --watch=false --browsers=ChromeHeadless` -> PASS (30 of 30 SUCCESS).
- Manual test needed: Test eye toggles, Confirm Password on Register, Forward/Back pagination on Rooms/Bookings/Users, and Forgot Password wrong answer alert + 1-hour ban.
- Result: PASS
- Notes: Push to GitHub (`git push origin main`) to redeploy `campusbook-frontend` on Render.

### 2026-12-09 - Full UI/UX Redesign (Student Mobile-First + Admin Sidebar + Dark Mode)
- Summary: Implemented deep blue/teal theme and dark mode toggle; added Student mobile bottom navigation (`Rooms`, `My Bookings`, `Dashboard`, `Profile`) and Admin sidebar (`Dashboard`, `Approvals`, `Rooms`, `Users`); upgraded Browse Rooms with type chips, bottom-sheet filters (capacity slider + equipment checkboxes), equipment icons, skeleton loaders, and empty states; upgraded Room Detail with 30-day date strip (Sundays disabled), 08:00-20:00 vertical timeline, and Booking bottom sheet with attendees stepper, live duration validation, and next-available-slot suggestion; upgraded Student Dashboard (hero card + status tiles) and My Bookings (`Active bookings: X / 3` progress bar, status tabs, red rejection reason box, 60-min cancel guard with tooltip); upgraded Admin Dashboard clickable Pending card, Reject reason dialog with live 5-char counter, drag-and-drop photo upload, and User enable/disable confirm dialog.
- Impact note:
  - Files changed: `styles.scss`, `status-chip.component.ts`, `layout.component.{ts,html,scss}`, `room-list.component.{ts,html,scss}`, `room-filters-sheet.component.ts`, `availability.model.ts`, `room-detail.component.{ts,html,scss}`, `booking-sheet.component.ts`, `dashboard.component.ts`, `my-bookings.component.{ts,html,scss}`, `admin-dashboard.component.{html,scss}`, `admin-bookings.component.ts`, `reject-booking-dialog.component.ts`, `admin.service.ts`, `photo-upload-dialog.component.ts`, `admin-users.component.ts`, `PROGRESS.md`.
  - Existing features affected: `F-INFRA-01`, `F-ROOM-01..02`, `F-FILE-01`, `F-BOOK-01..05`, `F-DASH-01`, `F-ADM-01..03`.
- Schema change (entity fields added/removed): no.
- Impacted existing features checked (IDs): `F-INFRA-01`, `F-ROOM-01..02`, `F-FILE-01`, `F-BOOK-01..05`, `F-DASH-01`, `F-ADM-01..03`.
- Automated tests run:
  - Frontend: `npm run build` -> PASS; `npm test -- --watch=false --browsers=ChromeHeadless` -> PASS (30 of 30 SUCCESS).
- Manual test needed: Test mobile bottom nav, dark mode, room filters bottom sheet, 30-day timeline + booking sheet, My Bookings quota & 60-min cancel tooltip, and Admin sidebar + reject modal + drag-and-drop photo upload.
- Result: PASS
- Notes: Push to GitHub (`git push origin main`) to redeploy `campusbook-frontend` on Render.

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
| KI-02 | Agent sandbox cannot bind to localhost:8080 / localhost:4200, so the local startup smoke check cannot be run by the agent. Run manually by Oishi. | 3 | Low | OPEN |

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
