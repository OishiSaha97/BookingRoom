# CampusBook Basic - Room Booking System: Requirements

A simpler version of CampusBook: **no Docker and no Flyway**. You run MySQL, the Spring Boot backend, and the Angular frontend directly on your computer.
Stack: Spring Boot, Angular, MySQL.
One-sentence pitch: "A web app where students find a free room, book a time slot, and an admin approves the request."

## 1. What is simplified compared with the full version

| Topic | Basic version |
|---|---|
| Docker | Not used. Install MySQL locally, run backend with Maven and frontend with `ng serve`. |
| Flyway | Not used. Hibernate creates and updates tables (`ddl-auto=update`). Demo data comes from `data.sql`. |
| Auth | JWT access token only (valid 2 hours). No refresh tokens. Roles USER and ADMIN. |
| Equipment | A simple text field on the room (for example "Projector, Whiteboard"), not a separate table. |
| Time zone | All times are campus local time (`LocalDateTime`). No UTC conversion. |
| Concurrency | Overlap check inside one transaction. (Row locking is a documented "next improvement".) |
| Tests | JUnit 5 and Mockito, plus Spring Boot tests with an in-memory H2 database. No Testcontainers (it needs Docker). |
| CI | GitHub Actions runs backend tests (H2) and frontend test and build. |

All the core skills still show: JWT, role-based access, pagination/filtering/sorting, file upload, global exception handling and validation, OpenAPI/Swagger, tests, CI.

## 2. Tech stack

| Layer | Choice |
|---|---|
| Backend | Java 21, Spring Boot 3.x (latest stable), Spring Web, Spring Security, Spring Data JPA, Bean Validation |
| Database | MySQL 8 (local install). H2 for tests only. |
| Auth | JWT (jjwt library), BCrypt password hashing |
| Docs | springdoc-openapi (Swagger UI at `/swagger-ui.html`) |
| Frontend | Angular (latest stable), standalone components, Angular Material, Reactive Forms |
| Tests | JUnit 5, Mockito, `@SpringBootTest` / `@DataJpaTest` with H2 |
| CI | GitHub Actions |

Use current stable versions and pin them in `pom.xml` and `package.json`.

## 3. Roles

- **USER**: browse rooms, create bookings, see and cancel own bookings, edit profile.
- **ADMIN**: everything USER can do, plus manage rooms, approve/reject bookings, see all bookings and users, simple statistics.

Create the admin automatically on startup with a small `CommandLineRunner` if no admin exists. Email and password come from `application-local.yml` (not committed to Git).

## 4. Functional requirements

### 4.1 Authentication (FR-AUTH)

- FR-AUTH-1: Register with email, full name, password (min 8 chars). Email must be unique (case-insensitive). New users get role USER.
- FR-AUTH-2: Login returns a JWT access token and the user info (id, email, name, role).
- FR-AUTH-3: Passwords stored with BCrypt, never returned.
- FR-AUTH-4: Profile: view and update full name; change password (needs current password).
- FR-AUTH-5: Logout in the frontend simply deletes the token.

### 4.2 Rooms (FR-ROOM)

A room has: name (required, 2-80 chars), building (required), floor, type (`LECTURE_ROOM`, `LAB`, `MEETING_ROOM`, `STUDY_ROOM`), capacity (1-500), equipment text (max 200), description (max 500), `requiresApproval` flag, `active` flag, optional photo.

- FR-ROOM-1: ADMIN creates, updates, activates/deactivates and deletes rooms. A room with future PENDING/APPROVED bookings cannot be deleted (409).
- FR-ROOM-2: Logged-in users list and view active rooms. ADMIN also sees inactive rooms.
- FR-ROOM-3: Room list supports pagination (`page`, `size`, max 50), sorting (`sort=capacity,desc`; allowed: name, capacity, building, floor) and filters: `q` (name or building contains), `type`, `minCapacity`, `equipment` (equipment text contains the word).
- FR-ROOM-4: Availability for one room and one date: opening hours and booked time slots (no names of other users).

### 4.3 Photo upload (FR-FILE)

- FR-FILE-1: ADMIN uploads one photo per room (png, jpg, webp).
- FR-FILE-2: Max 2 MB. Check content type and the file signature (magic bytes).
- FR-FILE-3: Files are saved in a local folder `./uploads` (path from configuration) with random UUID names. The file name is stored in the room table.
- FR-FILE-4: Any logged-in user can view a room photo. Replacing or deleting a photo deletes the old file.

### 4.4 Bookings (FR-BOOK)

A booking has: room, user, title (3-80 chars), attendees (1 up to capacity), start time, end time, status.
Statuses: `PENDING`, `APPROVED`, `REJECTED`, `CANCELLED`.

Rules (each gets a clear error message and a stable error code):

- BR-1: End is after start. Duration at least 30 minutes and at most 4 hours.
- BR-2: Start is in the future and at most 30 days ahead.
- BR-3: Booking is on one day, inside opening hours (Mon-Sat, 08:00-20:00, configurable in `application.yml`).
- BR-4: Attendees at most the room capacity.
- BR-5: Room is active.
- BR-6: No overlap with another PENDING or APPROVED booking of the same room. Overlap means `new.start < existing.end AND new.end > existing.start`. Back-to-back bookings are allowed.
- BR-7: A user can have at most 3 future PENDING/APPROVED bookings.
- BR-8: If the room does not require approval, status is APPROVED, otherwise PENDING.
- BR-9: Allowed transitions: PENDING to APPROVED, REJECTED, or CANCELLED; APPROVED to CANCELLED. Other changes give 409.
- BR-10: The owner can cancel own booking up to 60 minutes before start.
- BR-11: ADMIN approves or rejects PENDING bookings. Reject needs a comment (min 5 chars).

Functional items:

- FR-BOOK-1: Create booking (all rules above).
- FR-BOOK-2: "My bookings": pagination, filter by `status`, sorted by start time (newest first by default).
- FR-BOOK-3: Booking details: owner or ADMIN only (others get 404).
- FR-BOOK-4: Cancel booking (owner).
- FR-BOOK-5: ADMIN booking list: pagination, filter by `status`, `roomId`, date range; actions approve and reject.

### 4.5 Dashboard and admin (FR-DASH, FR-ADM)

- FR-DASH-1: User dashboard: next 5 upcoming bookings and counts by status.
- FR-ADM-1: Admin dashboard: number of pending requests, today's bookings, total rooms, total users.
- FR-ADM-2: ADMIN user list (pagination, search by email/name). Enable/disable user (not self). Disabled users cannot log in.
- FR-ADM-3: All `/api/admin/**` endpoints return 403 for USER.

### 4.6 Errors and validation (FR-ERR)

- FR-ERR-1: One global `@RestControllerAdvice` returns this JSON:
  ```json
  {
    "timestamp": "2026-11-16T10:15:30",
    "status": 409,
    "error": "BOOKING_CONFLICT",
    "message": "The room is already booked for this time",
    "path": "/api/bookings",
    "fieldErrors": []
  }
  ```
- FR-ERR-2: Status mapping: 400 validation or rule error, 401 not logged in or bad token, 403 forbidden, 404 not found, 409 conflict, 413 file too large, 415 bad file type, 500 unexpected (no stack trace in the response).
- FR-ERR-3: Custom exceptions: `ResourceNotFoundException`, `ConflictException`, `BusinessRuleException`.

## 5. Non-functional requirements

- NFR-1: Only register, login, Swagger, and health are public. Everything else needs a valid token.
- NFR-2: CORS allows only `http://localhost:4200` (configurable).
- NFR-3: No secrets in Git. JWT secret and DB password live in `application-local.yml` (ignored by Git); commit `application-local.example.yml`.
- NFR-4: Layers: controller -> service -> repository. Controllers return DTOs, never entities.
- NFR-5: Service-layer test coverage at least 60%.
- NFR-6: Frontend works on a phone width (360 px) and desktop.
- NFR-7: Avoid N+1 queries in list endpoints.
- NFR-8: Add DB indexes with JPA annotations: bookings by (room, status, start, end) and by (user, status).

## 6. Data model (created by Hibernate)

```
users
  id, email (unique), password_hash, full_name, role (USER|ADMIN),
  enabled, created_at

rooms
  id, name, building, floor, type, capacity, equipment, description,
  requires_approval, active, photo_filename, created_at
  UNIQUE (building, name)

bookings
  id, room_id -> rooms, user_id -> users, title, attendees,
  start_time, end_time, status, review_comment, reviewed_by -> users,
  created_at, updated_at
  INDEX (room_id, status, start_time, end_time)
```

Setting: `spring.jpa.hibernate.ddl-auto=update` for local development. Demo rooms are loaded by `data.sql` (use `INSERT ... WHERE NOT EXISTS` or a runner that checks the count, so restarts do not duplicate data).
Without Flyway you cannot track schema history: write in the README that production would use migrations.

## 7. REST API

Base path `/api`.

| Method | Path | Role | Description |
|---|---|---|---|
| POST | /auth/register | public | Register |
| POST | /auth/login | public | Login, returns token |
| GET | /users/me | auth | Current profile |
| PUT | /users/me | auth | Update name |
| PUT | /users/me/password | auth | Change password |
| GET | /rooms | auth | List (page, size, sort, q, type, minCapacity, equipment, active) |
| GET | /rooms/{id} | auth | Room details |
| POST | /rooms | ADMIN | Create room |
| PUT | /rooms/{id} | ADMIN | Update room |
| PATCH | /rooms/{id}/active | ADMIN | Activate/deactivate |
| DELETE | /rooms/{id} | ADMIN | Delete room |
| POST | /rooms/{id}/photo | ADMIN | Upload photo (multipart `file`) |
| GET | /rooms/{id}/photo | auth | Get photo |
| GET | /rooms/{id}/availability?date=2026-11-16 | auth | Opening hours + booked slots |
| POST | /bookings | auth | Create booking |
| GET | /bookings/my | auth | My bookings (page, status) |
| GET | /bookings/{id} | auth | Details (owner or ADMIN) |
| PATCH | /bookings/{id}/cancel | auth | Cancel |
| GET | /dashboard/me | auth | User dashboard |
| GET | /admin/bookings | ADMIN | All bookings (status, roomId, from, to, page) |
| PATCH | /admin/bookings/{id}/approve | ADMIN | Approve |
| PATCH | /admin/bookings/{id}/reject | ADMIN | Reject (comment required) |
| GET | /admin/dashboard | ADMIN | Summary numbers |
| GET | /admin/users | ADMIN | Users list |
| PATCH | /admin/users/{id}/enabled | ADMIN | Enable/disable |

## 8. UI design (Angular)

Clean light theme, indigo primary color, cards, status chips: PENDING amber, APPROVED green, REJECTED red, CANCELLED grey.

### 8.1 Pages and routes

| Route | Page | Guard |
|---|---|---|
| /login, /register | Auth forms | guest only |
| /dashboard | Upcoming bookings and counts | auth |
| /rooms | Room list with search, filters, sort, pagination | auth |
| /rooms/:id | Room details, day timeline, booking form | auth |
| /bookings | My bookings with status tabs | auth |
| /profile | Profile and password | auth |
| /admin/dashboard | Summary numbers | ADMIN |
| /admin/bookings | All bookings, approve/reject | ADMIN |
| /admin/rooms | Room table, create/edit form, photo upload | ADMIN |
| /admin/users | User list | ADMIN |
| /forbidden, /** | 403 and 404 pages | none |

### 8.2 Wireframes

Room list:

```
+--------------------------------------------------------------------+
| CampusBook   Dashboard  Rooms  My bookings  [Admin v]  Oishi [Out] |
+--------------------------------------------------------------------+
| [Search.........] [Type v] [Min seats: 20] [Equipment: projector]  |
| Sort: [Capacity v]                                                 |
| +---------------+ +---------------+ +---------------+              |
| | (photo)       | | (photo)       | | (photo)       |              |
| | Lab 2.14      | | Room A.101    | | Study 0.05    |              |
| | Lab | 24 seats| | Lecture | 80  | | Study | 6     |              |
| | [View / Book] | | [View / Book] | | [View / Book] |              |
| +---------------+ +---------------+ +---------------+              |
|                      < 1 2 3 >   12 per page                       |
+--------------------------------------------------------------------+
```

Room details with booking:

```
+--------------------------------------------------------------------+
| < Rooms    Lab 2.14 - Building B, floor 2                          |
| (photo)    Lab | 24 seats | Projector, PCs                         |
| Date [16 Nov 2026]   08  09  10  11  12  13  14  15 ... 20         |
|                      |   |###|###|   |   |   |   |                 |
|                          booked           free                     |
| Book this room                                                     |
| Title [..............]  Attendees [12]                             |
| Start [10:00 v]  End [12:00 v]            [ Request booking ]      |
+--------------------------------------------------------------------+
```

Admin bookings:

```
+---------------------------------------------------------------------+
| Booking requests   [Status: Pending v] [Room v] [Date range]        |
| | Lab 2.14 | 16 Nov 10:00-12:00 | Oishi | PENDING                 | |
| |                        [Approve] [Reject]                       | |
|                      < 1 2 3 >                                      |
+---------------------------------------------------------------------+
```

### 8.3 UI rules

- Reactive Forms with inline errors; server error messages shown in a snackbar and near the form.
- Loading indicator and empty states; confirm dialog for cancel, reject, delete.
- The token is stored in `localStorage` (note this trade-off in the README). An HTTP interceptor adds the `Authorization` header; on 401 the user is sent to /login.
- Times are shown in campus local time.

## 9. Project structure

```
campusbook-basic/
+-- backend/
|   +-- pom.xml
|   +-- src/main/java/com/campusbook/
|   |   +-- CampusBookApplication.java
|   |   +-- config/          OpenApiConfig, CorsConfig, AppProperties, AdminSeeder
|   |   +-- security/        SecurityConfig, JwtService, JwtAuthFilter
|   |   +-- controller/      AuthController, UserController, RoomController,
|   |   |                    BookingController, DashboardController, Admin*Controller
|   |   +-- service/         AuthService, UserService, RoomService, BookingService,
|   |   |                    FileStorageService, DashboardService, AdminService
|   |   +-- repository/      UserRepository, RoomRepository, BookingRepository
|   |   +-- entity/          User, Room, Booking, enums
|   |   +-- dto/             request/ and response/ records
|   |   +-- specification/   RoomSpecifications, BookingSpecifications
|   |   +-- exception/       GlobalExceptionHandler, custom exceptions, ApiError, ErrorCode
|   +-- src/main/resources/
|   |   +-- application.yml
|   |   +-- application-local.example.yml
|   |   +-- data.sql
|   +-- src/test/
|       +-- java/com/campusbook/   service/, controller/, integration/
|       +-- resources/application-test.yml   (H2)
+-- frontend/
|   +-- angular.json, package.json
|   +-- src/app/
|       +-- core/       auth service, interceptor, guards, models, api services
|       +-- shared/     confirm-dialog, status-chip, empty-state, loader
|       +-- features/   auth/, dashboard/, rooms/, bookings/, profile/, admin/
|       +-- app.routes.ts, app.config.ts
+-- uploads/             (ignored by Git, created at runtime)
+-- requirements.md, testing.md, PROGRESS.md, AGENTS.md
+-- .github/workflows/ci.yml
+-- .gitignore, README.md
```

## 10. How to run locally (no Docker)

1. Install Java 21, Maven, Node LTS, MySQL 8.
2. Create the database once:
   ```
   CREATE DATABASE campusbook CHARACTER SET utf8mb4;
   CREATE USER 'campus'@'localhost' IDENTIFIED BY 'choose-a-password';
   GRANT ALL ON campusbook.* TO 'campus'@'localhost';
   ```
3. Copy `application-local.example.yml` to `application-local.yml` and fill DB password, JWT secret, admin email/password.
4. Backend: `cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=local` (port 8080).
5. Frontend: `cd frontend && npm install && ng serve` (port 4200, proxy `/api` to 8080 with `proxy.conf.json`).

## 11. CI (GitHub Actions)

On every push and pull request:

1. Backend job: Java 21, `mvn -B verify` (tests use H2, no database service needed).
2. Frontend job: Node, `npm ci`, unit tests headless, `npm run build`.
3. Add a status badge to the README.

## 12. Delivery plan (5 steps)

| Step | Scope |
|---|---|
| 1 | Setup and auth: both projects, MySQL config, error handling, Swagger, register/login with JWT, roles, Angular login/register, interceptor, guards, CI |
| 2 | Rooms: CRUD for admin, list with search/filter/sort/pagination, photo upload, Angular room pages and admin room form |
| 3 | Bookings: rules, overlap check, availability, my bookings, cancel, Angular timeline and booking form, user dashboard |
| 4 | Admin: approve/reject queue, admin dashboard, user management |
| 5 | Polish, more tests, CI complete, README with screenshots, final regression |

After each step Oishi tests manually with `testing.md` before the next step starts.

## 13. Next improvements (not part of the basic version)

Add Flyway, Docker Compose, refresh tokens, room row locking, Testcontainers, equipment table, recurring bookings, email notifications.

## 14. Definition of done

- All FR, BR, and NFR items done, or listed as "not done" in `PROGRESS.md`.
- A new developer can run it following the README (section 10) in under 15 minutes.
- CI is green on the main branch.
- README contains: description, screenshots, architecture diagram, run steps, API overview, test steps, design decisions, limitations.
