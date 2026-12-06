# AGENTS.md - Instructions for the AI coding agent (Antigravity)

You are building **CampusBook Basic**, a room booking system, with Spring Boot (backend), Angular (frontend), and MySQL.
**Do not use Flyway.** Docker is allowed for Render deployment; local development runs directly on your machine.
The developer is Oishi. She tests manually after every step. Follow these instructions exactly.

## 1. Source-of-truth files (read before every task)

| File | Purpose |
|---|---|
| `requirements.md` | What to build: features, business rules, API, data model, UI, structure. Do not invent features outside it. |
| `testing.md` | How each step will be tested. Your work must pass these tests. |
| `PROGRESS.md` | Tracking file: step status, feature registry, dependency map, change log, known issues. |
| `AGENTS.md` | These rules. |

If a requirement is unclear or two files disagree, STOP and ask. Do not guess.

## 2. Hard rules

1. Work on ONE step at a time. Never start the next step until the developer writes "Step N approved".
2. Do exactly the scope of the current step. No extra features, and no refactors of finished steps unless fixing a bug.
3. Before writing code for a step or a new feature, do the **Pre-change check** (section 4).
4. After finishing, do the **Post-change check** (section 5) and update `PROGRESS.md`.
5. No Flyway. Docker is allowed for Render deployment (`backend/Dockerfile` + `render.yaml`). Demo data is loaded by `data.sql` or a runner and must not duplicate on restart.
6. Never commit secrets. `application-local.yml` is in `.gitignore`; commit only `application-local.example.yml`.
7. Never return entities from controllers. Use DTOs.
8. Never disable tests or loosen assertions to make them pass. Fix the code.
9. Small meaningful commits: `feat(bookings): add overlap check`, `fix(auth): reject disabled user`.
10. If a command or test fails, show the error, fix the root cause, run again. Do not hide failures.
11. Use current stable versions of Java 21, Spring Boot 3.x, Angular, Node LTS. Pin versions.
12. Business rules BR-1 to BR-11 in `requirements.md` are the heart of the project. Implement each in the service layer with a stable error code and at least one unit test.

## 3. Coding standards

Backend:
- Packages: `config, security, controller, service, repository, entity, dto, specification, exception`.
- Controller -> Service -> Repository. Business rules live in services.
- Bean Validation on request DTOs (`@Valid`). Rule violations throw custom exceptions with an `ErrorCode`; `GlobalExceptionHandler` converts them to the standard error JSON.
- Use `Specification` for dynamic filters. Whitelist sortable fields. Cap page size at 50. Avoid N+1 queries.
- Time: inject a `java.time.Clock` bean; never call `LocalDateTime.now()` directly in services. All times are campus local time.
- Booking creation runs in one `@Transactional` method: validate, check overlap, save.
- Ownership: booking details and "my bookings" are scoped to the logged-in user unless ADMIN. Other users' bookings return 404.
- Tests: JUnit 5 + Mockito for services; `@WebMvcTest` for controllers; `@DataJpaTest` / `@SpringBootTest` with H2 (`application-test.yml`) for repositories and integration.
- OpenAPI annotations on controllers (`@Operation`, `@ApiResponse`).

Frontend:
- Standalone components, lazy-loaded feature routes, Reactive Forms, Angular Material.
- `core/` for singletons (auth, interceptor, guards, API services), `shared/` for reusable UI, `features/` for pages.
- Functional interceptor and guards. API base URL from environment config; use `proxy.conf.json` for local development.
- Typed models for every API response. No `any`.
- Loading states, empty states, snackbars, confirm dialogs. Map backend `error` codes to friendly messages.
- Unit tests for services, guards, interceptor, and key components.

## 4. Pre-change check (before any step or any new feature)

1. Read `PROGRESS.md`: current status, feature registry, dependency map, known issues.
2. Identify existing features your change touches, directly or through the dependency map.
3. Write a short **Impact note** at the top of your reply and in the change log:
   - Files you will change
   - Existing features that could be affected (IDs like F-BOOK-02)
   - Tests you will add or update
4. Run the full automated test suite BEFORE changing code to confirm a green baseline:
   ```
   cd backend  && mvn -B verify
   cd frontend && npm ci && npm test -- --watch=false --browsers=ChromeHeadless && npm run build
   ```
   If the baseline is red, report it and fix it first (or ask).

## 5. Post-change check (after any step or any new feature)

1. Run the full automated test suite again. Everything must be green.
2. Start the backend and frontend locally; check `/actuator/health` and that the app loads.
3. Re-test every feature listed in your Impact note (add or update automated tests).
4. Update `PROGRESS.md`:
   - Feature registry: add or update rows (files, endpoints, tests, status).
   - Dependency map: add new dependencies.
   - Change log: append one entry (date, step, summary, files, impacted features, tests run, result).
   - Known issues: add anything unresolved.
5. Print this summary to the developer:
   ```
   STEP N COMPLETE
   Built: ...
   Tests run: <commands + results>
   Impacted existing features checked: ...
   How to start: (backend command, frontend command)
   Please test with testing.md section N (and the regression suite, section 6).
   Waiting for "Step N approved" before continuing.
   ```
6. Stop. Do not continue to the next step.

## 6. Adding a new feature later (after all 5 steps)

Follow the same loop: Pre-change check, implement, add tests, Post-change check.
Extra rules:
- List the existing endpoints, tables, and UI pages the feature touches.
- Because there is no Flyway, say clearly in the change log when an entity change alters the schema, and check that existing data still works.
- Booking rules are shared by create and approve: reuse one validator, do not copy logic.
- Keep API changes backward compatible, or update every caller and its tests.
- Add cases to `testing.md`, and add to the regression suite if core.
- Run the complete regression suite (`testing.md` section 6), not only the new tests.

## 7. The 5 steps

### Step 1 - Setup and authentication

Goal: both projects run, and users can register and log in.

Tasks:
1. Create the structure from `requirements.md` section 9 (`backend/`, `frontend/`, `.github/workflows/`).
2. Backend: Spring Boot project (Web, Security, Data JPA, Validation, MySQL driver, H2 for tests, Actuator, springdoc-openapi, jjwt, test dependencies). `AppProperties` (opening hours, limits, JWT, upload path) and a `Clock` bean.
3. `application.yml` (shared settings), `application-local.example.yml` (DB, JWT secret, admin, CORS), `application-test.yml` (H2). `.gitignore` for `application-local.yml`, `uploads/`.
4. Entities `User` (+ `Role` enum), `UserRepository`. Admin seeder runner that creates the admin from config only if none exists.
5. `GlobalExceptionHandler`, `ApiError`, `ErrorCode`, custom exceptions, JSON 404 for unknown routes.
6. Security: `SecurityConfig` (stateless, public: register, login, Swagger, health; `/api/admin/**` ADMIN only), `JwtService`, `JwtAuthFilter`, CORS for `http://localhost:4200`. Disabled users cannot log in or use an old token.
7. `AuthController`/`AuthService` (register, login), `UserController`/`UserService` (profile, change password). FR-AUTH-1 to FR-AUTH-5.
8. OpenAPI config with bearer scheme.
9. Backend tests: AuthService unit tests (register duplicate, login wrong password, disabled user), JwtService tests, one `@SpringBootTest` with H2 for register -> login -> `/users/me`, one controller test for the error format.
10. Frontend: Angular app with Angular Material, routing, layout shell, login and register pages, profile page, `AuthService`, functional HTTP interceptor (adds token, on 401 go to login), auth/guest/role guards, `proxy.conf.json`.
11. Frontend tests: AuthService, interceptor, guards.
12. GitHub Actions `ci.yml` (backend `mvn -B verify`; frontend install, test, build).
13. README start (how to run locally, section 10 of the requirements) and create `PROGRESS.md` entries.

Acceptance: `testing.md` section 1 (S1-01 to S1-22) and section 7 (SEC-01, SEC-02, SEC-06).

### Step 2 - Rooms

Goal: the catalog of bookable rooms.

Tasks:
1. Entity `Room`, enum `RoomType`, `RoomRepository`, `RoomSpecifications`. Demo data in `data.sql` (6-8 rooms, safe on restart).
2. `RoomController`/`RoomService`: create, update, activate/deactivate, delete (prepare the future-booking check; no bookings exist yet), details, list with `q`, `type`, `minCapacity`, `equipment`, `active` (admin only), sorting whitelist, page size cap 50. FR-ROOM-1 to FR-ROOM-3.
3. `FileStorageService` + photo endpoints: size limit 2 MB, content type and magic-byte validation, UUID file names, folder from config, 413 and 415 errors, delete old file on replace or room delete. FR-FILE-1 to FR-FILE-4.
4. Backend tests: service unit tests, specification tests (H2), controller tests for 403/404/validation, file validation tests.
5. Frontend: room list (cards, debounced search, filters, sort, paginator, empty state), room detail page (photo, details; booking area placeholder), admin rooms page (table, create/edit form, photo upload, activate toggle, delete confirm), navigation.
6. Frontend tests: room API service, room form.
7. Update Swagger docs and `PROGRESS.md`.

Acceptance: `testing.md` section 2 including regression items.

### Step 3 - Bookings

Goal: the core of the system.

Tasks:
1. Entity `Booking`, enum `BookingStatus`, `BookingRepository` with the overlap query and indexes (JPA annotations).
2. `BookingService.create` with BR-1 to BR-8 using one reusable `BookingValidator`; a clear `ErrorCode` for each rule.
3. Cancel (BR-9, BR-10) with the status transitions guarded in one method.
4. `GET /rooms/{id}/availability`. Room delete now returns 409 if future PENDING/APPROVED bookings exist.
5. `BookingController`: create, my bookings (status filter, pagination), details (owner or ADMIN, else 404), cancel. `GET /dashboard/me`.
6. Backend tests: unit tests for every rule with a fixed `Clock` (include back-to-back, exactly 30 minutes, exactly 4 hours, 60-minute cancel limit, capacity equal to the limit); repository test for the overlap query; integration test for create -> cancel -> rebook.
7. Frontend: room detail booking section (day timeline from availability endpoint, booking form with error mapping), my bookings page (status tabs, pagination, cancel with confirm), user dashboard, status chip component.
8. Frontend tests: timeline component, booking form, my-bookings component.
9. Update Swagger docs and `PROGRESS.md` (dependencies: bookings depend on rooms and users; room delete depends on bookings).

Acceptance: `testing.md` section 3 including the regression suite (section 6).

### Step 4 - Admin features

Goal: approval workflow and management.

Tasks:
1. `AdminBookingController`: list with filters (`status`, `roomId`, date range) and pagination; approve; reject with a comment of at least 5 characters (BR-11).
2. `AdminController`: dashboard numbers, users list with search and pagination, enable/disable (not self).
3. Backend tests: approve/reject transitions, invalid transitions, 403 for USER, disable user blocks login.
4. Frontend admin pages: dashboard, bookings list with approve/reject dialog, users page, 403 and 404 pages; the reject comment is visible to the booking owner.
5. Update Swagger docs and `PROGRESS.md`.

Acceptance: `testing.md` section 4 and the regression suite.

### Step 5 - Polish and final

Goal: finish and document.

Tasks:
1. Responsive polish (360 px), accessibility basics, loading and error states everywhere.
2. Security review: CORS, error responses, validation limits, no secrets in logs.
3. Fill test gaps; add a JaCoCo report; service coverage at least 60%.
4. Finalize CI (dependency cache, test reports as artifacts, status badge).
5. README: description, features, screenshots, architecture diagram, run steps, configuration, API overview, test steps, design decisions, limitations (no Flyway, no Docker, no refresh tokens, no row locking) and next ideas.
6. Run the complete regression suite and the manual checklist; record results in `PROGRESS.md`.

Acceptance: `testing.md` section 5, section 7, and the full regression suite pass. CI is green.
