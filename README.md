# InternLink Backend

AI-powered internship discovery and placement platform — Spring Boot REST API backing the InternLink mobile app (students) and web admin portal (employers/universities/admin), per `InternLink_PRD_Refined.docx`.

This document is the handoff reference for the **frontend team**: how to run the backend, how auth works, and the complete API surface by portal.

## 1. Status

All PRD functional requirements (student, employer, university, and AI-engine portals) are implemented and covered by integration tests. See §8 for a short list of intentional scope decisions and known limitations worth knowing before you build against this API.

- 111 tests, all passing (`./mvnw verify`)
- JaCoCo line/instruction coverage over the required 70% gate

## 2. Tech Stack & Architecture

| Layer | Technology |
|---|---|
| Language / runtime | Java 25, Spring Boot 4.1 |
| Web | Spring MVC (`spring-boot-starter-webmvc`), stateless REST, JWT bearer auth |
| Persistence | PostgreSQL, Spring Data JPA / Hibernate, Flyway migrations (`src/main/resources/db/migration`) |
| Auth | JWT (`io.jsonwebtoken`/jjwt), BCrypt password hashing, role-based `@PreAuthorize` |
| AI | Google Gemini (free tier) for AI document drafting + match re-ranking, called via `RestClient` — optional, degrades gracefully when unconfigured |
| Push | Firebase Cloud Messaging (FCM) v1 HTTP API via OAuth2 service-account exchange — optional, no-ops when unconfigured |
| PII protection | AES/GCM field-level encryption on email/phone (`EncryptedStringConverter`) across all four account types |

**Architecture**: a single Spring Boot service exposes REST endpoints under four role namespaces — `/api/students/**`, `/api/companies/**`, `/api/universities/**`, `/api/admin/**` — plus shared `/api/auth/**` and `/api/listings/**`. One Postgres database backs both the student-facing mobile client and the employer/university-facing web portal; there is no separate admin database. Every entity that's a distinct login (`Student`, `Company`, `University`, `Admin`) has its own JWT `role` claim, and every business-data table carries an explicit foreign key to its owning account for tenant isolation (enforced in the service layer, not just by query filters).

## 3. Running Locally

### Prerequisites
- JDK 25 (this repo pins `java.version=25` in `pom.xml`)
- PostgreSQL reachable at `localhost:5432` with a `internlink` database (and a `internlink_test` database if you'll run tests)

### Required environment variables

The app **fails fast at startup** if these aren't set — there are no baked-in defaults, intentionally, so a real deployment can never run on a publicly-known secret:

| Variable | Purpose |
|---|---|
| `JWT_SECRET` | Base64-encoded HMAC key for signing session JWTs |
| `CONTACT_ENCRYPTION_KEY` | Base64-encoded AES key for encrypting email/phone at rest |
| `ADMIN_BOOTSTRAP_PASSWORD` | Password for the auto-seeded first admin account (email defaults to `admin@internlink.local`, override with `ADMIN_BOOTSTRAP_EMAIL`) |

### Optional environment variables

| Variable | Default | Purpose |
|---|---|---|
| `DB_USERNAME` / `DB_PASSWORD` | `postgres` / `postgres` | Postgres credentials |
| `JWT_EXPIRATION_MS` | `2592000000` (30 days) | JWT lifetime; renewed on every request while active (see §4) |
| `GEMINI_API_KEY` | *(empty → disabled)* | Enables AI document drafting + match re-ranking |
| `FCM_SERVICE_ACCOUNT_JSON` | *(empty → disabled)* | Raw Firebase service-account JSON; enables real push delivery |
| `FCM_PROJECT_ID` | *(empty)* | Firebase project ID, required alongside the service account JSON |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:*,http://127.0.0.1:*` | Comma-separated list of allowed origin patterns — **set this to your deployed frontend origin(s) once you're past local dev**, e.g. `https://app.internlink.example,https://admin.internlink.example` |

### Run

```bash
export JWT_SECRET=$(openssl rand -base64 32)
export CONTACT_ENCRYPTION_KEY=$(openssl rand -base64 32)
export ADMIN_BOOTSTRAP_PASSWORD=ChangeMeNow123!
cd backend
./mvnw spring-boot:run
```

The API listens on **`http://localhost:8081`**. Flyway applies all migrations automatically on startup.

### Run tests

```bash
cd backend
export JWT_SECRET=... CONTACT_ENCRYPTION_KEY=... ADMIN_BOOTSTRAP_PASSWORD=...
./mvnw verify
```

(Test resources have their own fixed local-only secrets in `src/test/resources/application-test.properties`, so tests don't need the same values as your dev env — any valid values work for local `spring-boot:run`.)

The integration tests run against a real Postgres instance and truncate most tables between tests, but deliberately **do not** truncate `admins` — `AdminBootstrapRunner` only seeds the admin row once per application context (`count() == 0`), so wiping it every test would leave later tests with no admin to log in as. This means if you ever run the test suite against a database that already has a leftover `admins` row from a previous run with a *different* `ADMIN_BOOTSTRAP_PASSWORD`, admin-login tests will fail with spurious `401`s. Fix: `TRUNCATE TABLE admins RESTART IDENTITY CASCADE;` once, then re-run.

## 4. Authentication

- **Login/register** endpoints return a JWT (`AuthResponse.token`). Send it as `Authorization: Bearer <token>` on every subsequent request.
- **Sliding expiry**: every authenticated request that succeeds returns a fresh token in the `X-Renewed-Token` response header. Frontend clients should **always read this header and replace their stored token with it** — this is how a token effectively "stays alive" for an active user without a separate refresh-token flow. If a user is inactive for the full `JWT_EXPIRATION_MS` window (30 days by default), their last-issued token expires and they must log in again.
- **Logout**: `POST /api/auth/logout` (any authenticated role) immediately revokes the token used to call it — and any other token issued before that moment for the same account — even though JWTs are otherwise stateless. Call this on explicit user logout and discard the stored token client-side regardless.
- **Roles**: `STUDENT`, `EMPLOYER`, `UNIVERSITY`, `ADMIN`. Every endpoint below is annotated with the role(s) allowed to call it; a wrong-role call returns `403`.
- **Suspension / erasure**: an admin-suspended or self-erased account is blocked at the auth layer on its very next request (both new logins and already-issued tokens), not just at login.

## 5. Conventions

- Base path: `/api`. No global API versioning yet (`/api/v1` prefix not used).
- All request/response bodies are JSON.
- Dates are ISO-8601 (`LocalDate` → `"2026-09-10"`, `LocalDateTime` → `"2026-09-10T10:00:00"`).
- **Error shape** (all 4xx/5xx responses, via a global exception handler):
  ```json
  {
    "timestamp": "2026-07-18T10:00:00",
    "status": 409,
    "error": "Conflict",
    "message": "You have already applied to this listing",
    "fieldErrors": null
  }
  ```
  `fieldErrors` is only populated (as `{"fieldName": "message"}`) on `400` bean-validation failures; otherwise `null`.
- No pagination on any list endpoint yet — all list endpoints return the full result set for the caller's own scope (their own applications, their own listings, etc.), which is fine at current expected data volumes but worth flagging if you're building an infinite-scroll UI ahead of a real pagination API.

## 6. API Reference

### 6.1 Auth (`/api/auth`) — no token required except `/logout`

| Method & Path | Body | Notes |
|---|---|---|
| `POST /students/register` | `{fullName, email?, phoneNumber?, password, consentAccepted}` | Either `email` or `phoneNumber` required (not both). `consentAccepted` **must be `true`** (GDPR consent capture) or the request is rejected with `400`. Returns `AuthResponse` (`201`). |
| `POST /students/login` | `{email, password}` | `email` field accepts **either** the student's email or phone number as the identifier — same field name for both. |
| `POST /companies/register` | `{companyName, email, phoneNumber?, password, consentAccepted}` | Returns `AuthResponse` (`201`). Company starts **unverified** — a `verificationToken` is generated server-side (24h validity) and logged (no real email sender wired yet; see §8). |
| `POST /companies/verify-email` | `{token}` | Marks the company verified. Company **cannot post listings until verified** (`403`). |
| `POST /companies/login` | `{email, password}` | |
| `POST /universities/register` | `{name, contactEmail, password, consentAccepted}` | |
| `POST /universities/login` | `{email, password}` | |
| `POST /admins/login` | `{email, password}` | Admin has no self-registration — seeded once at startup from `ADMIN_BOOTSTRAP_EMAIL`/`ADMIN_BOOTSTRAP_PASSWORD`. |
| `POST /logout` | *(none)* | **Requires auth** (any role). Revokes the calling token immediately. |

`AuthResponse` shape: `{token, tokenType: "Bearer", accountId, email, role}`.

### 6.2 Student Portal (`/api/students`) — role `STUDENT`

| Method & Path | Body / Params | Response | Notes |
|---|---|---|---|
| `GET /me` | | `StudentMeResponse` | Full profile incl. subscription state, free-application count. |
| `PUT /me` | `UpdateStudentProfileRequest` (all fields optional/partial-update) | `StudentMeResponse` | Fields: `fullName, universityId, background, program, level, skills[], careerInterests[], targetCompanies[], preferredLocation, willingToRelocate, personalEssay`. |
| `POST /me/subscription` | `{plan: "WEEKLY"\|"MONTHLY"\|"YEARLY"}` | `StudentMeResponse` | See §7 for when this is required. |
| `PUT /me/device-token` | `{fcmToken}` | `StudentMeResponse` | Register a device's FCM token to receive real push notifications (no-op without server-side FCM config, see §3). |
| `GET /me/export` | | `StudentDataExportResponse` `{profile, applications[], bookmarks[], notifications[]}` | GDPR self-service data export. |
| `DELETE /me` | | `204` | GDPR self-service erasure — anonymizes PII, revokes all sessions, blocks future login. **Irreversible.** |
| `GET /recommendations` | | `MatchResultDto[]` `{internshipId, title, companyName, matchScore}` | AI-ranked, computed fresh every call from the current profile — no caching, so it reflects the latest `PUT /me` immediately. |
| `POST /applications` | `{listingId}` | `ApplicationResponse` (`201`) | One-tap apply. Blocked with `402` if free-application quota is exhausted or student has an unresolved acceptance and no active subscription (see §7). |
| `GET /applications` | | `ApplicationResponse[]` | Includes `status` (`APPLIED\|UNDER_REVIEW\|ACCEPTED\|REJECTED`) and `promptSubscription: boolean` — **use this flag to trigger the subscribe paywall UI**, don't infer it yourself. |
| `GET /applications/{id}/stages` | | `ApplicationStageProgressResponse[]` | Multi-stage pipeline progress, if the listing has one. |
| `PUT /applications/{id}/stages/current/meeting-link` | `{meetingLink}` | `ApplicationStageProgressResponse` | Student submits their own Zoom/Meet link for the **current** stage — only valid while that stage's type is `INTERVIEW`; `409` otherwise. |
| `GET /bookmarks` | | `BookmarkResponse[]` | |
| `POST /bookmarks` | `{listingId}` | `BookmarkResponse` (`201`) | `409` if already bookmarked. |
| `DELETE /bookmarks/{listingId}` | | `204` | |
| `GET /notifications` | | `NotificationResponse[]` `{id, type, message, createdAt}` | In-app feed; `type` ∈ `APPLICATION_STATUS_CHANGED\|STAGE_TRANSITION\|INTERVIEW_SCHEDULED`. Real push is best-effort on top of this (see §3/§7). |
| `POST /applications/{appId}/documents/draft` | `{documentType: "COVER_LETTER"\|"APPLICATION_ESSAY"\|"INTRO_EMAIL"}` | `DocumentDraftResponse` | AI drafts a document from the student's profile + the target listing. `503` if AI is unconfigured, `502` if the AI call fails. |
| `GET /applications/{appId}/documents` | | `DocumentDraftResponse[]` | |
| `PATCH /applications/{appId}/documents/{docId}` | `{draftText}` | `DocumentDraftResponse` | Edit the draft text — **only while status is `DRAFT`** (`409` after approval). This is the "review and edit" step the PRD requires before anything is submitted. |
| `POST /applications/{appId}/documents/{docId}/approve` | | `DocumentDraftResponse` | `DRAFT → APPROVED`. Required before submit. |
| `POST /applications/{appId}/documents/{docId}/submit` | | `DocumentDraftResponse` | `APPROVED → SUBMITTED`; only now does the employer see it. There is **no code path that skips approval** — full automation is not possible server-side today. |

`DocumentDraftResponse`: `{id, documentType, status, draftText}`, `status` ∈ `DRAFT\|APPROVED\|SUBMITTED`.

`StudentMeResponse`: `{id, fullName, email, phoneNumber, universityId, universityName, background, program, level, skills[], careerInterests[], targetCompanies[], preferredLocation, willingToRelocate, personalEssay, subscriptionPlan, subscriptionActive, subscriptionExpiresAt, freeApplicationsRemaining, suspended, createdAt}`.

### 6.3 Employer Portal (`/api/companies`) — role `EMPLOYER`

| Method & Path | Body / Params | Response | Notes |
|---|---|---|---|
| `GET /me` | | `CompanyMeResponse` | |
| `POST /resend-verification` | | `204` | Issues a fresh verification token; `409` if already verified. |
| `GET /me/export` | | `CompanyDataExportResponse` `{profile, listings[]}` | GDPR export. |
| `DELETE /me` | | `204` | GDPR erasure — anonymizes PII, **suspends the account** (so its listings stop appearing to students), revokes sessions. |
| `POST /listings` | `CreateListingRequest` | `ListingResponse` (`201`) | Only `title` is required server-side today (see §8) — `description, duration, location, remote, industry, deadline, allowance, requiredSkills[]` are all accepted but optional. `403` if the company isn't verified yet. |
| `GET /listings` | | `ListingResponse[]` | Own listings only. |
| `GET /listings/{id}` | | `ListingResponse` | Own listing only (`404` otherwise). |
| `PUT /listings/{id}` | `UpdateListingRequest` (partial) | `ListingResponse` | |
| `POST /listings/{id}/close` | | `ListingResponse` | Sets status to `CLOSED`; closed listings drop out of student browse/recommendations. |
| `GET /listings/{id}/applications?status=ACCEPTED` | | `ApplicantResponse[]` | `status` query param is optional, any `ApplicationStatus` value. |
| `PATCH /applications/{id}/status` | `{status: "ACCEPTED"\|"REJECTED"}` | `ApplicantResponse` | Direct accept/reject for listings **without** a multi-stage pipeline. Only `ACCEPTED`/`REJECTED` are accepted (`400` otherwise); `409` if the application is enrolled in a pipeline — use the stage-decision endpoint below instead. |
| `GET /applications/{id}/documents` | | `DocumentDraftResponse[]` | **Only `SUBMITTED`** documents are visible here — drafts/approved-but-unsubmitted documents are never exposed to the employer. |
| `POST /listings/{listingId}/stages` | `{name, type}` | `StageResponse` (`201`) | `type` ∈ `FORM_REVIEW\|INTERVIEW\|MANAGER_SESSION\|CUSTOM`. Stages are ordered by creation order (`stageOrder`). |
| `GET /listings/{listingId}/stages` | | `StageResponse[]` | |
| `GET /applications/{id}/stages` | | `ApplicationStageProgressResponse[]` | |
| `PUT /applications/{id}/stages/current/interview-link` | `{interviewLink, interviewLinkExpiresAt}` | `ApplicationStageProgressResponse` | Sets a time-limited scheduling link for the current stage — only valid while its type is `INTERVIEW` (`409` otherwise). `interviewLinkExpiresAt` must be a future timestamp. Approving the stage after the link has expired is blocked (`409`) — issue a new link first. |
| `POST /applications/{id}/stages/current/decision` | `{decision: "APPROVE"\|"REJECT"}` | `ApplicationStageProgressResponse` | Approving the last stage sets the application to `ACCEPTED`; approving a non-last stage advances to the next `PENDING` stage and notifies the student; rejecting at any stage sets `REJECTED` and stops the pipeline. |

`ApplicationStageProgressResponse`: `{id, stageOrder, stageName, stageType, status, interviewLink, interviewLinkExpiresAt, studentMeetingLink, decidedAt, createdAt}`. `status` ∈ `PENDING\|APPROVED\|REJECTED`.

`CompanyMeResponse`: `{id, companyName, email, phoneNumber, verified, description, website, suspended, createdAt}`.

### 6.4 University Portal (`/api/universities`) — role `UNIVERSITY`

| Method & Path | Response | Notes |
|---|---|---|
| `GET /me` | `UniversityMeResponse` | |
| `GET /me/export` | `UniversityMeResponse` | GDPR export (profile fields only — a university's roster isn't its own personal data). |
| `DELETE /me` | `204` | GDPR erasure. |
| `GET /students` | `StudentPlacementResponse[]` `{studentId, fullName, email, program, level, placementStatus, applicationCount}` | `placementStatus` ∈ `NOT_STARTED\|SEARCHING\|PLACED`, derived live from that student's applications — not a stored field. |
| `GET /statistics` | `PlacementStatisticsResponse` `{totalStudents, notStartedCount, searchingCount, placedCount, totalApplications}` | |
| `GET /companies` | `CompanyEngagementResponse[]` `{companyId, companyName, applicationCount, acceptedCount}` | Companies actively engaging this university's students. |

`UniversityMeResponse`: `{id, name, contactEmail, suspended, createdAt}`.

Also: `GET /api/universities` (role `STUDENT`) → `UniversitySummaryResponse[]` `{id, name}` — the picklist students use to associate themselves with a university via `PUT /api/students/me {universityId}`.

### 6.5 Admin Portal (`/api/admin`) — role `ADMIN`

| Method & Path | Response | Notes |
|---|---|---|
| `GET /metrics` | `AdminMetricsResponse` | Platform-wide counts: students, companies, universities, listings (open/closed), applications (total/accepted/rejected). |
| `GET /students` / `GET /companies` / `GET /universities` | List of `*MeResponse` | Full account list for moderation. |
| `GET /listings` | `ListingResponse[]` | All listings platform-wide. |
| `POST /students/{id}/suspend` / `.../unsuspend` | `StudentMeResponse` | Suspension blocks login and existing sessions immediately. |
| `POST /companies/{id}/suspend` / `.../unsuspend` | `CompanyMeResponse` | Suspended companies' listings disappear from student browse/recommendations immediately. |
| `POST /universities/{id}/suspend` / `.../unsuspend` | `UniversityMeResponse` | |
| `POST /listings/{id}/takedown` | `ListingResponse` | Force-closes a listing regardless of owner. |

### 6.6 Shared

| Method & Path | Role | Response | Notes |
|---|---|---|---|
| `GET /api/listings` | `STUDENT` | `ListingResponse[]` | Browse all `OPEN` listings from non-suspended companies. This is the student-facing discovery feed. |
| `GET /api/listings/{id}` | `STUDENT` | `ListingResponse` | `404` if the listing's company is suspended, even if the ID is otherwise valid. |
| `GET /actuator/health` | none | Spring Boot health check | Public, no auth. |

**Not for direct frontend integration:** `POST /api/match` (role `STUDENT`) is a stateless, low-level matching utility left over from before the profile-driven recommendation engine existed — it takes a raw student profile + internship list in the request body and returns scores with no persistence or ownership binding. **Use `GET /api/students/recommendations` instead**; it's the one that's wired to the real database and the AI re-ranking pass.

## 7. Business Rules Cheat-Sheet

- **Free applications**: every student starts with **3** free applications (`freeApplicationsRemaining` on `StudentMeResponse`). Each successful `POST /applications` decrements it (unless subscribed). At 0, further applies return `402 Payment Required`.
- **Subscribe-on-acceptance**: once a student has an `ACCEPTED` application, further applies to *new* listings are blocked with `402` unless they have an active subscription — check `ApplicationResponse.promptSubscription` to know when to show the paywall, and `POST /students/me/subscription` to start one (`WEEKLY`/`MONTHLY`/`YEARLY`).
- **Multi-stage pipelines are optional per listing.** A listing with no stages configured uses the simple `PATCH /companies/applications/{id}/status` accept/reject flow. Once an employer adds stages via `POST /companies/listings/{id}/stages`, all *future* applicants to that listing go through the pipeline instead — `updateStatus` returns `409` for any application already enrolled in one.
- **Interview links, two directions**: the employer's `interviewLink` (via `PUT .../interview-link`) is a time-limited scheduling link with an enforced expiry; the student's `studentMeetingLink` (via `PUT .../meeting-link`) is their own submitted Zoom/Meet link, with no expiry. Both are visible to both sides on the same stage-progress object.
- **AI document drafts can never skip review.** The status machine (`DRAFT → APPROVED → SUBMITTED`) is enforced server-side; there's no way to submit without an explicit approve step in between, and edits are only possible pre-approval.
- **Push notifications** are always recorded in-app (`GET /students/notifications`) regardless of configuration. Real device push additionally requires (a) `FCM_SERVICE_ACCOUNT_JSON` + `FCM_PROJECT_ID` set server-side, and (b) the student having called `PUT /students/me/device-token`. Missing either is silent (logged, not an error) — don't rely on push as the sole notification channel; always also poll/display the in-app feed.
- **GDPR erasure is destructive and immediate**: it anonymizes the account's own PII and instantly revokes all of that account's active sessions (any in-flight request with the old token gets `401` on its next call). Applications/listings/notifications tied to the account are **not** deleted (kept for the counterparty's legitimate record), only the account's own identity fields are scrubbed.

## 8. Known Limitations / Intentional Scope Decisions

- **Listing field validation is loose by design.** Only `title` is required on `POST /companies/listings`; duration/location/deadline/allowance/requiredSkills can be filled in later via `PUT`. If product wants these mandatory at creation, that's a validation-layer change, not a data-model change.
- **No pagination yet** on any list endpoint (see §5).
- **Email sending is not wired up.** Company verification tokens and any other "email" actions are logged server-side, not actually sent — there's no SMTP/SES/SendGrid integration. Verification tokens currently need to reach the company some other way (e.g. surfaced directly in a web admin UI) until a real mailer is added.
- **`CORS_ALLOWED_ORIGINS` defaults to localhost only.** Set this env var to your deployed frontend origin(s) before pointing a non-local frontend at a non-local backend instance, or every request will be blocked by CORS.
- **`POST /api/match`** is a legacy/internal endpoint — see §6.6. Don't build against it.

## 9. Where Things Live (for backend contributors)

- Controllers: `backend/src/main/java/.../controller/`
- Business logic: `backend/src/main/java/.../service/`
- Entities: `backend/src/main/java/.../entity/`
- DB migrations: `backend/src/main/resources/db/migration/` (Flyway, sequential `V1__...sql`)
- Security/JWT: `backend/src/main/java/.../security/`
- Integration tests (MockMvc, real Postgres): `backend/src/test/java/.../domain/` and `.../auth/`
