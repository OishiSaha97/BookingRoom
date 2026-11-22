# CampusBook Basic - Manual Testing Guide

Use this after each step. Do not start the next step until the current step passes.
Record results in `PROGRESS.md` (step table and manual test log).

## 0. Tools and conventions

- Start MySQL (service running), then:
  - Backend: `cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=local`
  - Frontend: `cd frontend && ng serve`
- Frontend: http://localhost:4200
- API: http://localhost:8080/api
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health
- Use Swagger "Authorize" (paste the token) or Postman.
- Use two browsers (normal + private window): one USER, one ADMIN.
- Accounts: `user1@test.com`, `user2@test.com` (create in Step 1), admin from `application-local.yml`.
- Opening hours: Mon-Sat 08:00-20:00. Use dates in the near future.
- Result values: PASS, FAIL, BLOCKED. Put each bug into "Known issues" in `PROGRESS.md`.

Automated checks before each manual session (the agent runs them too):

```
cd backend  && mvn -B verify
cd frontend && npm ci && npm test -- --watch=false --browsers=ChromeHeadless && npm run build
```

## 1. Step 1 - Setup and auth

| ID | Test | Expected |
|---|---|---|
| S1-01 | Start backend with MySQL running | App starts; tables `users`, `rooms`, `bookings` appear in the database |
| S1-02 | Open /actuator/health | `{"status":"UP"}` |
| S1-03 | Open Swagger UI | Page loads with API title and Authorize button |
| S1-04 | Open http://localhost:4200 | Angular app loads, no console errors |
| S1-05 | Call `/api/does-not-exist` | JSON error with timestamp, status, error, message, path |
| S1-06 | Register `user1@test.com` | 201, no password in response |
| S1-07 | Register same email again (also upper-case) | 409 with clear message |
| S1-08 | Register with bad email, password `abc`, empty name | 400 with `fieldErrors`; UI shows messages under inputs |
| S1-09 | Login with correct data | 200, token and user info |
| S1-10 | Login with wrong password | 401, generic message |
| S1-11 | `/api/users/me` without token / with token | 401 / 200 |
| S1-12 | `/api/admin/users` as USER | 403 |
| S1-13 | Use an expired or edited token | 401 |
| S1-14 | Open /dashboard logged out | Redirect to /login |
| S1-15 | Open /login while logged in | Redirect to /dashboard |
| S1-16 | Logout | Token removed, redirected to /login |
| S1-17 | Update name in /profile; change password (wrong current, then correct) | Name updates; wrong current password rejected; new password works |
| S1-18 | Set `enabled=0` in DB, then login | Login rejected with clear message |
| S1-19 | DB `users.password_hash` | BCrypt hash (starts with `$2`) |
| S1-20 | Admin from config | Admin can log in and has role ADMIN; restart does not create a second admin |
| S1-21 | Push to GitHub | CI is green |
| S1-22 | Repository check | `application-local.yml` and `uploads/` are in `.gitignore`; no secrets committed |

## 2. Step 2 - Rooms

Prepare: ADMIN in one browser, USER in another. Demo data should show 6-8 rooms.

| ID | Test | Expected |
|---|---|---|
| S2-01 | USER opens /rooms | Active rooms listed with type, capacity, equipment |
| S2-02 | ADMIN creates a room with all fields | 201, appears in list |
| S2-03 | Capacity 0 and capacity 501 | 400 each |
| S2-04 | Same building + name again | 409 |
| S2-05 | USER calls POST /api/rooms | 403 |
| S2-06 | Edit a room | Saved, visible after reload |
| S2-07 | Deactivate a room | Hidden from USER list; ADMIN can still see it |
| S2-08 | USER opens an inactive room by ID | 404 |
| S2-09 | Pagination with size 5 through all pages | Correct counts and last page |
| S2-10 | `size=500` | Capped to 50 or 400, never 500 items |
| S2-11 | Sort by name, capacity desc, building, floor | Correct order |
| S2-12 | Invalid sort field (`sort=password,asc`) | 400, not 500 |
| S2-13 | Search `q=lab` | Names or buildings containing "lab", case-insensitive |
| S2-14 | Filter by type, minCapacity, equipment word | Correct results; filters combine |
| S2-15 | Combine search + filter + sort + page 2 | Consistent; changing a filter resets to page 1 |
| S2-16 | No results | Empty state message |
| S2-17 | Upload a 500 KB jpg photo | Shown in list and detail; file exists in `uploads/`; name saved in DB |
| S2-18 | Replace the photo | New photo shown; old file deleted |
| S2-19 | Upload 3 MB image | 413 clear message |
| S2-20 | Upload `.exe` renamed to `.jpg` | 415 (signature check) |
| S2-21 | Upload as USER | 403 |
| S2-22 | Delete a room without bookings | Removed; photo file removed |
| S2-23 | Regression: S1-09, S1-12, S1-14 | Still PASS |

(Deleting a room with future bookings is tested in Step 3: S3-24.)

## 3. Step 3 - Bookings

Prepare: Room R1 with `requiresApproval=true`, Room R2 with `false`. Pick a future weekday D.

| ID | Test | Expected |
|---|---|---|
| S3-01 | USER books R1 on D 10:00-12:00 | 201, PENDING, shows in My bookings |
| S3-02 | USER books R2 on D 10:00-11:00 | 201, APPROVED immediately |
| S3-03 | user2 books R1 on D 11:00-13:00 (overlap) | 409 `BOOKING_CONFLICT` |
| S3-04 | user2 books R1 on D 12:00-13:00 (back-to-back) | 201 |
| S3-05 | Start in the past | 400 |
| S3-06 | 31 days ahead | 400 |
| S3-07 | End before start; 15-minute booking; 5-hour booking | 400 each |
| S3-08 | 07:00-09:00 and 19:00-21:00 | 400 `OUTSIDE_OPENING_HOURS` |
| S3-09 | A Sunday | 400 `OUTSIDE_OPENING_HOURS` |
| S3-10 | Booking that spans two days | 400 |
| S3-11 | Attendees above capacity; attendees 0 | 400 (`CAPACITY_EXCEEDED` for the first) |
| S3-12 | Title of 2 characters; empty title | 400 |
| S3-13 | Book an inactive room | 400/409 with clear code |
| S3-14 | USER creates a 4th future PENDING/APPROVED booking | 409/400 `BOOKING_LIMIT_REACHED` |
| S3-15 | Availability for R1 on D | Booked slots shown, no other users' names |
| S3-16 | UI timeline | Booked slots marked; clicking a free slot pre-fills start time |
| S3-17 | Cancel own PENDING booking (more than 60 min before start) | CANCELLED; slot free again (user2 can book it) |
| S3-18 | Cancel a booking starting in less than 60 minutes (change time in DB for the test) | 409/400 `CANCEL_TOO_LATE` |
| S3-19 | Cancel an already CANCELLED booking | 409 invalid transition |
| S3-20 | Open another user's booking by ID | 404 |
| S3-21 | My bookings: status tabs, pagination | Correct results |
| S3-22 | User dashboard | Upcoming bookings and counts match My bookings |
| S3-23 | Times in UI and DB | Same local time (no shift) |
| S3-24 | ADMIN deletes a room with a future booking | 409 clear message |
| S3-25 | Regression suite (section 6) | All PASS |

## 4. Step 4 - Admin

| ID | Test | Expected |
|---|---|---|
| S4-01 | ADMIN opens /admin/bookings | List with status, room, date filters and pagination |
| S4-02 | Approve a PENDING booking | APPROVED; user sees it |
| S4-03 | Reject with no comment; with 3 characters | 400 |
| S4-04 | Reject with valid comment | REJECTED; user sees the comment; slot free again |
| S4-05 | Approve an already REJECTED booking | 409 invalid transition |
| S4-06 | USER opens /admin/* in the browser | /forbidden; API returns 403 |
| S4-07 | Admin dashboard | Pending count, today's bookings, rooms and users counts match the database |
| S4-08 | ADMIN user list: search, pagination | Correct results |
| S4-09 | Disable user2 | user2 cannot log in (existing token also rejected on next request) |
| S4-10 | Enable user2 again | Login works |
| S4-11 | ADMIN disables self | Rejected with clear message |
| S4-12 | Regression suite (section 6) | All PASS |

## 5. Step 5 - Polish and final

| ID | Test | Expected |
|---|---|---|
| S5-01 | Phone width 360 px | No horizontal scroll; timeline and forms usable |
| S5-02 | Keyboard only on login and booking form | Focus visible; Enter submits |
| S5-03 | Stop the backend while UI is open | Friendly error message, no blank page |
| S5-04 | Fresh clone and README steps only | App runs without extra help |
| S5-05 | All automated tests | Green locally and in GitHub Actions |
| S5-06 | README and Swagger review | Complete; screenshots show the real UI |
| S5-07 | Security checks (section 7) | All PASS |
| S5-08 | Full regression (section 6) | All PASS |

## 6. Regression suite (run at the end of every step)

| ID | Check | Introduced in |
|---|---|---|
| R-01 | Backend starts, health UP, frontend loads | Step 1 |
| R-02 | Error format consistent (try a 400 and a 404) | Step 1 |
| R-03 | Register, login, `/users/me` | Step 1 |
| R-04 | Guards redirect logged-out users; USER gets 403 on admin APIs | Step 1 |
| R-05 | Rooms: list, search, filter, sort, pagination | Step 2 |
| R-06 | Admin can create/edit/deactivate room; USER cannot | Step 2 |
| R-07 | Photo upload and display; invalid files rejected | Step 2 |
| R-08 | Create booking (PENDING and auto-APPROVED rooms) | Step 3 |
| R-09 | Overlap rejected, back-to-back allowed | Step 3 |
| R-10 | Opening hours, capacity, limit rules enforced | Step 3 |
| R-11 | Cancel rules (owner, 60-minute limit) | Step 3 |
| R-12 | Availability timeline correct | Step 3 |
| R-13 | Approve and reject workflow | Step 4 |
| R-14 | Disabled user cannot log in | Step 4 |
| R-15 | All automated tests pass | Every step |

## 7. Security quick checks (after Step 1 and again in Step 5)

| ID | Test | Expected |
|---|---|---|
| SEC-01 | Edit the JWT payload to role ADMIN, call an admin API | 401 (bad signature) |
| SEC-02 | Use an expired token | 401 |
| SEC-03 | 10,000 characters in the title | 400, not 500 |
| SEC-04 | `<script>alert(1)</script>` as booking title | Shown as text, no script runs |
| SEC-05 | Guess booking IDs as USER | Others' bookings return 404 |
| SEC-06 | Check responses and logs | No stack traces, tokens, or passwords |
| SEC-07 | File name `../../x.jpg` | Saved with a random UUID name, no path traversal |

## 8. Test log template (copy into `PROGRESS.md`)

```
Step N - tested on YYYY-MM-DD by Oishi
Result: PASS / FAIL
Failed IDs: S3-03, S3-18
Notes: ...
```
