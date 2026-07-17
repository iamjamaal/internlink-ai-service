# InternLink AI Service — Remaining Work Implementation Plan

Generated 2026-07-17. This captures every gap found in a full FR-by-FR audit of the PRD
(`.docx_extract/plain.txt`) against the actual codebase, done after completing the three
originally-deferred features (subscribe-on-acceptance, notifications, AI doc-gen — all
DONE, tested, 55/55 green under JDK 25, not yet committed as of this writing).

Use this as the starting brief for a new session. Each item lists: what's missing, why it
matters, where to look, and a suggested approach — not a prescriptive implementation,
since the new session should verify current state first (this file could drift from the
code if other changes land before it's picked up).

**Before starting:** confirm `git log`/`git status` still matches this plan's assumptions
— re-run the gap-check spot-checks below rather than trusting this file blindly if time
has passed.

---

## Priority 1 — Real security/correctness gaps (not stubs, actual bugs)

### STATUS UPDATE (2026-07-17): Items 1, 2, and 3 below are DONE, tested, 61/61 green
under JDK 25, not yet committed. Decisions made with the user:
- **Item 1**: login still issues a JWT for unverified companies; only `createListing` is
  gated (403 if `!verified`). Confirmed by reachability check that every other
  company-mutating endpoint (`addStage`, `setInterviewLink`, `decideCurrentStage`,
  `updateStatus`) requires an owned `listingId`/`applicationId`, which is unreachable
  without first creating a listing — so no other gate is needed.
- **Item 2**: app-level column encryption chosen over infra-level. AES-256-GCM with a
  deterministic (HMAC-derived) nonce — required because `email`/`contactEmail` carry
  DB-level UNIQUE constraints and are looked up via equality (`findByEmail`). New:
  `security/crypto/ContactInfoEncryptionService.java` +
  `security/crypto/EncryptedStringConverter.java` (a `@Converter` `@Component`, Spring-DI'd
  into Hibernate — no extra config needed on Spring Boot's Hibernate integration), applied
  via `@Convert` to `Student.email`/`phoneNumber`, `Company.email`/`phoneNumber`,
  `University.contactEmail`. Migration `V5__widen_contact_info_columns_for_encryption.sql`
  widens the columns (ciphertext is longer than plaintext). Key: `app.encryption.key`
  (`CONTACT_ENCRYPTION_KEY` env var), same dev-default pattern as `app.jwt.secret`.
  **Residual, flagged not fixed**: any pre-existing plaintext rows in a real (non-test) DB
  would fail to decrypt on read — fine for greenfield/test DBs, would need a one-time
  re-encryption pass before pointing this at a DB with real prior data. Also, plaintext
  emails still appear in `log.info` calls in `CompanyAuthService`/`NotificationService`
  (console-only, not DB-at-rest, but worth knowing if "encrypted at rest" is read to
  include logs).
- **Item 3**: kept `MatchController` as-is (intentional public utility, still
  `hasRole('STUDENT')`-gated but decoupled from any stored profile) — documented with a
  javadoc explaining why, per user's explicit choice.

### 1. Company email verification is never enforced
**Gap:** `Company.verified` is tracked (`entity/Company.java`) and returned in
`CompanyMeResponse`, but nothing checks it. `CompanyAuthService.login()` doesn't check
`verified` before issuing a JWT, and `ListingService.createListing()` doesn't check it
before allowing a listing to be posted. An unverified company can fully operate today.
**Why it matters:** This is FR-E01 ("create and verify a company account") silently not
enforced — verification exists in name only.
**Where to look:** `service/CompanyAuthService.java` (`login` method), `service/ListingService.java`
(`createListing`), `security/` (SecurityConfig / filter chain), `dto/auth/AuthResponse.java`.
**Suggested approach:** Decide the exact gate — e.g. block `createListing` (and maybe
`login`, or issue a token but block mutating endpoints) for `!verified` companies with a
clear 403, matching the existing `ResponseStatusException`/`ConflictException` patterns.
Add integration tests mirroring the existing `CompanyVerificationIntegrationTest.java`
style (this repo already has extensive auth/verification test coverage to extend).

### 2. Sensitive contact info is not encrypted at rest (PRD §10.5)
**Gap:** PRD requirement (line 409 of the extracted PRD): "All sensitive user data
(passwords, contact info) must be encrypted at rest and in transit." Passwords are
hashed via `PasswordEncoder` (fine). Contact info — `email`, `phoneNumber` on `Student`,
`Company`, `University` — is stored in plaintext in Postgres.
**Why it matters:** Explicit NFR in the PRD; currently unmet for anything except passwords.
**Where to look:** `entity/Student.java`, `entity/Company.java`, `entity/University.java`,
`db/migration/` (would need a new migration + column type change if adding
column-level/application-level encryption), `application.properties` (datasource config).
**Suggested approach:** This is a real design decision, not a mechanical fix — options
range from column-level encryption (JPA `AttributeConverter` + a KMS-backed key) to
relying on at-rest disk/volume encryption at the infra layer (common in practice, and
arguably satisfies "at rest" without app changes) plus enforcing TLS for "in transit"
(usually a reverse-proxy/load-balancer concern, not app code). **Don't just start coding
this — ask the user which layer they want this enforced at before implementing anything**,
since the two approaches have very different scope (app-level crypto vs. infra config).

### 3. `MatchController` (`POST /api/match`) accepts an arbitrary client-supplied profile
**Gap:** `controller/MatchController.java` takes a raw `MatchRequestDto` (student profile
+ internship list) directly from the request body and scores it via `MatchingService`,
bypassing `RecommendationService` and the student's actual stored profile entirely. Any
caller can submit an arbitrary "profile" to get match scores against arbitrary listings.
**Why it matters:** Not a named PRD requirement, but a real design/security smell — no
ownership check, no link to a real student, duplicate/parallel path to the "real"
recommendations endpoint (`GET /api/students/recommendations`).
**Where to look:** `controller/MatchController.java`, `service/MatchingService.java`,
`service/RecommendationService.java`.
**Suggested approach:** Clarify with the user whether this endpoint is intentionally a
public/stateless "try the matching algorithm" utility (e.g., for a demo or the AI service
being called by another internal service) or dead/leftover surface that should be removed
or locked down with auth + ownership checks like every other endpoint in this codebase.

---

## Priority 2 — PRD requirements with deliberate MVP stubs (already flagged as conscious decisions)

These aren't bugs — they were explicit scope calls made this session or inherited from
earlier ones. Listed here so a future session doesn't have to re-derive *why* they're
incomplete, and can decide whether to graduate them to full implementations.

### 4. Push notifications are a log stub, not real delivery (FR-S07/S08)
**Current state:** `service/NotificationService.java` persists a `Notification` row and
logs via `log.info` — no Firebase Cloud Messaging (or any push) integration. Student must
poll `GET /api/students/notifications`.
**To graduate this:** Needs a Firebase project + service account (PRD names FCM
specifically) that the user has not provisioned. If/when available: add
`firebase-admin` SDK dependency, a `FcmPushSender` seam analogous to `AiDraftGenerator`
(interface + real impl, stubbable in tests the same way `GeminiDraftGenerator` is), and
call it from `NotificationService.notify()` alongside the existing persistence.

### STATUS UPDATE (2026-07-17): Item 5 below is DONE, tested, 73/73 green under JDK 25,
still uncommitted (working tree only — see the git-attribution note the user gave this
session, no commits are being made without explicit request). User chose "build
persistence + explicit approval gate". New `Document` entity (`entity/Document.java`,
`entity/enums/DocumentStatus.java`: DRAFT/APPROVED/SUBMITTED) + `V7__add_documents.sql`.
`POST .../documents/draft` now persists a `Document` row (was previously stateless);
new `GET .../documents` (list own), `POST .../documents/{id}/approve`,
`POST .../documents/{id}/submit` — submit requires APPROVED status first (409 otherwise),
approve requires DRAFT status first (409 otherwise), enforcing "mandatory review before
submission" as a real gate, not just structurally. Also added a company-side endpoint,
`GET /api/companies/applications/{id}/documents`, since "submit to the employer" is
meaningless if the employer can never see it — this goes slightly beyond the literal
"persistence + approval gate" ask, flagging it as a conscious addition. It only ever
returns SUBMITTED documents (never DRAFT/APPROVED), scoped to the company's own listing
via the same `findByIdAndListing_Company_Id` ownership pattern used elsewhere.

### 5. AI-drafted documents have no persistence or review-screen state (FR-AI04)
**Current state:** `POST /api/students/applications/{id}/documents/draft` returns a
stateless string. No `Document`/`Draft` entity, no submit/approve endpoint exists
anywhere in the backend — because there is no "submission" concept for AI documents at
all in this codebase yet. The "mandatory review before submission" requirement is
satisfied structurally (nothing auto-submits anything), not via an explicit gate.
**To graduate this:** Only worth doing if a real "submit this cover letter to the
employer" flow gets designed elsewhere in the product — don't build persistence/approval
machinery speculatively. If/when that flow exists, revisit whether the draft should be
persisted and require an explicit `approved=true` flag before being attached to an
`Application`.

### STATUS UPDATE (2026-07-17): Item 6 below is DONE, tested, 70/70 green under JDK 25,
not yet committed. User chose "block new applications" (not a broader lockout, not
frontend-only). `ApplicationService.apply()` now rejects with 402 Payment Required when
`existsByStudentIdAndStatus(studentId, ACCEPTED) && !subscriptionActive` — same condition
`ApplicationResponse.promptSubscription` already used, kept consistent. Everything else
(viewing applications/recommendations/bookmarks, existing applications) stays accessible;
only new applications are blocked. Verified the gate fires on **both** acceptance paths:
direct `PATCH .../status` → ACCEPTED, and multi-stage pipeline final-stage approval
(`ApplicationStageService` also sets `ACCEPTED` there) — confirmed by grep, then pinned
with a dedicated integration test driving a single-stage pipeline to acceptance and
asserting the lockout fires. Subscribing lifts the lockout (tested).

### 6. Subscription is not actually forced on acceptance (FR-S09)
**Current state:** `POST /api/students/me/subscription` lets a student self-serve a plan
at any time (this was intentional — it also has to be reachable *before* acceptance, to
support the existing free-application-limit gate in `ApplicationService.apply()`).
`ApplicationResponse.promptSubscription` is a derived, read-only flag
(`status == ACCEPTED && !subscriptionActive`) — informational only. Nothing on the
backend prevents a student from continuing to use the platform without subscribing after
acceptance.
**Why this was left as-is:** The PRD's "must prompt the student to subscribe" reads as a
UX requirement (frontend shows a modal/prompt), not necessarily a hard backend lockout —
and no payment gateway exists to make a real subscription enforceable anyway.
**To revisit:** Ask the user whether post-acceptance platform access should actually be
restricted for non-subscribed students (e.g., block new applications, hide certain
features) — this would be a real behavior change, not just a flag, so needs explicit
sign-off before implementing.

---

## Priority 3 — Gaps outside this session's original scope (pre-existing, PRD-level)

### STATUS UPDATE (2026-07-17): Items 7 and 8 below are DONE, tested, 68/68 green under
JDK 25, not yet committed. Decisions made with the user:
- **Item 7**: chose "phone number as login identifier, same password" (not SMS OTP).
  `phoneNumber` on `Student` now has a DB-level unique constraint (migration
  `V6__add_student_phone_number_unique_constraint.sql`; Postgres UNIQUE allows multiple
  NULLs, so students without a phone are unaffected). New `StudentLoginRequest` DTO
  (kept the JSON field named `email` for wire compatibility with the shared `LoginRequest`
  used by company/university login, but dropped the `@Email` format constraint so a
  phone number validates too) — `StudentAuthService.login()` tries `findByEmail` then
  `findByPhoneNumber`. Company/university login/registration are untouched.
- **Item 8**: chose an LLM re-ranking pass over extending the heuristic. New
  `service/ai/MatchReRankingService.java` re-ranks only the top-10 heuristic candidates
  using `personalEssay`/`background`/`targetCompanies` as an LLM-scored "fit" dimension
  (blended `heuristic*0.7 + fit*0.3`), reusing the existing `AiDraftGenerator` seam (no
  new AI plumbing). **Scoped to `RecommendationService` only** — `MatchingService.match()`
  itself and `MatchController`'s stateless utility endpoint (item 3) are untouched, since
  `MatchController`'s caller-supplied `StudentProfileDto` doesn't carry essay/background/
  targetCompanies and item 3 deliberately kept that endpoint decoupled from any real
  profile. Fails open: any AI-provider problem (unconfigured, network, unparseable
  response) falls back to the unmodified heuristic scores — verified with both a unit
  test (fake `AiDraftGenerator`) and an integration test proving the real recommendations
  endpoint still returns pure heuristic scores when Gemini is unconfigured (the case in
  this test environment). **Residual, not yet exercised**: the real-Gemini-configured
  path (`extractJsonArray` parsing an actual model response) has never run against a live
  key — a chatty response could defeat the bracket-matching and silently fall back. Worth
  eyeballing one real response the first time a `GEMINI_API_KEY` is actually configured,
  to confirm re-ranking engages rather than silently no-op'ing forever.

### 7. Student registration/login is email-only (FR-S01)
**Gap:** PRD says "register using their university email **or phone number**."
`RegisterStudentRequest` / `StudentAuthService.login()` only support email.
`phoneNumber` exists as a profile field but has no auth role.
**Suggested approach:** Decide whether phone-based registration means SMS OTP (needs an
SMS provider — new external dependency, same category of decision as the Gemini/FCM
choices) or just "phone number as a login identifier with the same password" (much
simpler, no new dependency). Ask the user before picking.

### 8. "AI Matching Engine" is a hand-written heuristic, not ML, and ignores stated inputs (FR-AI01)
**Gap:** `MatchingService.match()` is a weighted heuristic (~50% skill overlap, 25%
location, 25% interest match). PRD §3.4 explicitly lists personal essay, background, and
target companies as matching inputs — the current implementation uses none of those
three.
**Suggested approach:** This is a legitimately large scope item (real ML integration) vs.
a smaller one (extend the heuristic to factor in `targetCompanies` and use
`personalEssay`/`background` as weak signals, e.g. keyword overlap). Given the Gemini
integration built this session, an LLM-based re-ranking or scoring pass (using the same
`AiDraftGenerator`-style seam pattern) is a plausible middle ground worth proposing to the
user rather than assuming which direction they want.

---

## Priority 4 — Non-functional requirements not yet verified (PRD §10)

### STATUS UPDATE (2026-07-17): §10.6 coverage measurement is DONE
Added `jacoco-maven-plugin` (0.8.13 — 0.8.12 doesn't support Java 25 class files;
`Unsupported class file major version 69`) to `pom.xml`. Actual coverage: **90.2%
instruction / 91.4% line**, well above the PRD's 70% target — driven entirely by this
repo's integration-test suite (MockMvc + real Postgres), not narrow unit tests, since
that's the style this codebase already uses throughout. Added a `jacoco:check` execution
bound to the `verify` phase (not `test`, so the fast `mvn test` loop is unaffected) that
fails the build if instruction coverage drops below 0.70 — `mvn verify` confirmed green.
No individual class is uncovered; the lowest are `InternlinkAiServiceApplication` (37.5%,
just Spring Boot main-method boilerplate) and `GeminiDraftGenerator` (56.2%, its real
HTTP-calling method is intentionally never exercised against the live API in tests).

Not gap-checked file-by-file this session — flagging as open questions for a future
audit, not confirmed gaps:

- **§10.5** OWASP Mobile Security Top 10 — no security review has been run on this
  codebase; the `/security-review` skill (available in Claude Code) would be the natural
  next step before any real launch.
### STATUS UPDATE (2026-07-17): §10.6 admin dashboard is DONE
Added a dedicated `Admin` entity (`ADMIN` role added to `security/Role.java`) with
no self-registration endpoint — the only admin account is created by
`AdminBootstrapRunner` (an `ApplicationRunner`, not a Flyway seed, since ciphertext
for the encrypted email column can't be produced outside the app's converter) from
`app.admin.bootstrap-email` / `app.admin.bootstrap-password`, defaulting to
`admin@internlink.local` / `ChangeMeNow123!` if unset. **This default password must be
overridden via `ADMIN_BOOTSTRAP_PASSWORD` in any real environment** — same pattern as
the JWT/encryption secrets, but higher stakes since it's a directly login-able
full-access credential, not just a key at rest.

`/api/admin/**` is gated with `@PreAuthorize("hasRole('ADMIN')")` at the controller
level. Scope is "full management" per the user's choice: read-only metrics
(`GET /metrics`, counts of students/companies/universities/listings/applications by
status) plus mutating actions — suspend/unsuspend student, company, or university, and
take down a listing (sets it to `CLOSED`). 77/77 tests green (new `AdminIntegrationTest`,
4 tests, plus all prior).

### STATUS UPDATE (2026-07-17): suspend/revocation gap is now DONE
Both halves of the gap flagged above are fixed, 79/79 green
(`SuspensionEnforcementIntegrationTest`, 2 new tests):

- **Per-request revocation.** New `security/SuspensionChecker` (dispatches on
  `AuthenticatedAccount.role()` to `existsByIdAndSuspendedTrue` on the matching
  Student/Company/University repository; ADMIN is never suspendable). Wired into
  `JwtAuthenticationFilter` — a suspended account's SecurityContext is cleared on every
  request regardless of token validity, so a still-unexpired token stops working
  immediately after an admin suspends the account (verified: 200 before suspend, 401
  after, 200 again after unsuspend — same token throughout, no re-login).
- **Suspended-company listing enforcement.** `ListingRepository.findByStatusAndCompany_
  SuspendedFalse` replaces the plain status filter in `browseOpenListings()`, so a
  suspended company's open listings drop out of browse results immediately.
  `ApplicationService.apply()` now also rejects (409, same message as a closed listing)
  if `listing.getCompany().isSuspended()`, even though the listing's own `status` is
  still `OPEN` — closes the application path a company-level suspension didn't reach
  before.

Cost: one extra indexed-PK lookup per authenticated request (existsByIdAndSuspendedTrue),
consistent with this codebase's existing per-request DB-hit pattern — no caching layer
was introduced.

Still open, deliberately not built:
### STATUS UPDATE (2026-07-17): admin/suspension surface reviewed via `/security-review`, 2 findings fixed
Ran a fresh review over the full uncommitted tree (admin dashboard + suspension
enforcement had never been reviewed before). Authorization/IDOR scoping and the
suspension-revocation logic came back clean. Two MEDIUM findings confirmed at 8/10
confidence, both plaintext-secret/PII-in-logs, both fixed, 79/79 green:
- `CompanyAuthService.sendVerificationEmail()` logged the raw email-verification token —
  since this is a log-only stub (no real email sender), the log line was the only place
  the token was ever transmitted, and anyone with log access (broader than DB access in
  most deployments) could use it to mark an arbitrary company verified. Now logs only
  `company.getId()`.
- `NotificationService.notify()` logged the student's plaintext email on every
  notification, bypassing the AES-GCM encryption applied to `Student.email` at rest. Now
  logs only `student.getId()`.

- **§10.5** OWASP Mobile Security Top 10 — two `/security-review` passes have now run:
  the first at Priority 3 (general codebase, clean, no qualifying findings), the second
  covering the admin dashboard + suspension-enforcement surface (2 MEDIUM findings, both
  fixed — see above). No further review scheduled unless new surface area is added.
- **§10.1/10.4** Scalability/horizontal-scaling requirements — architectural, not really
  something to "implement" in a single slice; flag only if the user wants an explicit
  review against these.

---

## FINAL STATUS UPDATE (2026-07-17): full PRD-vs-code re-audit, 8 gaps found and fixed

After the entire ranked backlog above was closed out, a fresh two-pass, code-verified
audit (not just re-reading this file) re-checked every PRD functional/non-functional
requirement against the actual backend. Everything core held up; 8 concrete gaps
surfaced between the PRD's literal wording and what the code did. All 8 are now fixed,
92/92 tests green, `mvnw verify`'s JaCoCo 70% gate still passes, still uncommitted:

1. **FR-S01** — registration required email even though the PRD says "email OR phone."
   `RegisterStudentRequest.email` is no longer `@NotBlank`; `StudentAuthService.register()`
   requires at least one of email/phone; `Student.email` is now nullable (migration V10).
2. **FR-S09** — subscription plans had no duration; `subscribe()` set `active=true` forever
   regardless of WEEKLY/MONTHLY/YEARLY. Added `SubscriptionPlan.getDuration()` and
   `Student.subscriptionExpiresAt` (migration V11); `isSubscriptionActive()` is now
   derived (expiry-aware) rather than a bare stored flag — every existing call site
   automatically became expiry-aware with no other changes needed.
3. **FR-S08** — setting an interview link never notified the student. `setInterviewLink()`
   now sends a new `NotificationType.INTERVIEW_SCHEDULED` notification.
4. **FR-E06** — the interview-link expiry field was stored but never enforced.
   `decideCurrentStage()` now blocks APPROVE (not REJECT) on an INTERVIEW stage whose link
   has expired; `InterviewLinkRequest.interviewLinkExpiresAt` now requires `@Future`.
5. **§10.1** — the Gemini `RestClient` had no connect/read timeout, so a hung provider
   call blocked the request thread indefinitely. Added configurable timeouts
   (`app.gemini.connect-timeout-ms`/`read-timeout-ms`, defaults 3s/8s) via
   `JdkClientHttpRequestFactory`; verified with a real local slow-HTTP-server test proving
   fail-fast rather than hanging.
6. **§10.2** — no catch-all exception handler; unexpected errors fell through to Spring
   Boot's default `/error` shape. Added `@ExceptionHandler(Exception.class)` — but this
   required two additional explicit handlers alongside it
   (`ResponseStatusException`, `AccessDeniedException`, `HttpMessageNotReadableException`)
   because a bare catch-all in a `@RestControllerAdvice` intercepts *before* Spring's own
   default resolvers get a chance, silently turning most of the app's existing 400/403/404/
   409 responses into 500s. Caught immediately by the full suite going red, then patched
   with three additional handlers (`ResponseStatusException`, `AccessDeniedException`,
   `HttpMessageNotReadableException`) — but a post-hoc advisor review pointed out that
   patch-as-you-go only covers exception types a test happens to exercise, not the whole
   class of standard Spring MVC exceptions (e.g. a non-numeric `@PathVariable`, wrong HTTP
   method, unsupported media type). Verified the gap was real (a non-numeric path variable
   on an admin endpoint returned 500, not 400) and replaced the patchwork with the correct
   fix: `GlobalExceptionHandler extends ResponseEntityExceptionHandler`, overriding
   `handleExceptionInternal` (uniform `ErrorResponse` body for every standard MVC exception
   the base class handles) and `handleMethodArgumentNotValid` (keeps field-level validation
   detail). This is now exhaustive by construction rather than by enumeration — regression
   tests added for the non-numeric-path-variable and wrong-HTTP-method cases, 94/94 green.
7. **§10.5** — JWT expiry was fixed-30-days-from-issuance, not "30 days of inactivity" as
   the PRD states. Implemented sliding expiry: `JwtAuthenticationFilter` reissues a fresh
   30-day token on every authenticated request via an `X-Renewed-Token` response header,
   with no new DB/session state — a token genuinely expires only after 30 days with zero
   requests.
8. **§10.6** — "platform health" in the admin dashboard was business metrics only, no
   actual system-health endpoint. Added `spring-boot-starter-actuator`, exposing only
   `/actuator/health` (public, `show-details=never`).

This closes every item raised in the final requirements-vs-implementation pass. No further
gaps are queued.

---

## Suggested order for a new session

1. Read this file's "Before starting" note and re-verify assumptions with `git log` /
   `git status` / a quick `mvnw test` run.
2. **Priority 1, items 1 and 3** first — these are the closest to actual bugs/security
   holes, not scope decisions, and are cheap to fix once scoped.
3. **Item 2 (encryption at rest)** — needs a user decision on approach before any code;
   raise it early so it doesn't block the session if the answer takes discussion.
4. **Priority 3 items (7, 8)** — each needs an explicit scope/approach decision from the
   user (SMS OTP vs. simple phone login; heuristic tweak vs. LLM re-ranking) before
   implementing — don't guess.
5. **Priority 2 items (4, 5, 6)** — only pick these up if the user explicitly wants to
   graduate a stub to production-grade (e.g., they've since provisioned a Firebase
   project for FCM).
6. **Priority 4** — run `/security-review`, add JaCoCo, and only build an admin
   dashboard/role if the user confirms it's in scope — this is the largest single new
   feature on this list and shouldn't be started without explicit sign-off.

Same cadence as every prior slice in this project: one item (or tightly related pair) per
turn, build → test → advisor-review, full `mvnw test` suite green before moving on.
