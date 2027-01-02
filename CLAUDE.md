# CLAUDE.md — Nepal's Got Latent (Season 01)

This file is the project's rulebook. Read it fully at the start of every session.
Where any other note or document disagrees with it, this file wins.

## What this is

A website for **Nepal's Got Latent**, a live comedy and talent show recorded at Focus
Studio, Kathmandu, released on YouTube, Reels, Shorts and TikTok. Season 01 runs
September 2026 – January 2027. Expected volume: 300–2,000 entries per season.

1. **Public site** (`web/`) — one page: the 3D curtain hero and the audition form.
2. **API** (`api/`) — receives entries and serves the admin dashboard.
3. **Admin dashboard** (`admin/`) — two founders, Pratim and Ekbinder, review entries.

Most visitors use mid-range Android phones on 4G in Nepal. Build mobile-first.

---

## Working rules for Claude Code

- `main` is protected by a GitHub ruleset. It changes **only** through pull requests,
  and three checks must pass: `API (Java)`, `web (React)`, `admin (React)`.
- **Never** push to `main`, force-push, change repository settings, or merge a pull
  request. The founders merge in the browser.
- One branch per piece of work: `feat/…`, `fix/…`, `chore/…`, `docs/…`, `test/…`.
  Conventional commit messages (`feat(api): …`, `fix(api): …`).
- Show each command before running it. Show the full diff before committing.
- If anything unexpected happens, **stop and explain**. Don't work around it.
- Keep pull requests small: one idea per PR.
- Pratim is learning Spring Boot through this project. When you write Java, explain
  *why* the code is shaped the way it is, briefly, in your summary — not just what
  changed.
- The GitHub CLI is not signed in. Give the `pull/new/<branch>` link instead of
  opening pull requests.
- Review fixes go in as a **new commit** on the same branch. Never amend or rewrite
  pushed history.
- After a merge: `git switch main`, `git pull`, `git branch -D <branch>` (capital `-D`,
  since squash merges aren't recognised as merged), `git fetch --prune`.
- Never delete a branch on GitHub. GitHub deletes merged branches automatically.

---

## Local setup (as it actually is)

| Thing | Value |
|---|---|
| Repo | `~/ngl-website/ngl-web` |
| Java | Temurin 25. The IntelliJ project SDK must also be 25: IntelliJ's terminal passes the project JDK to any shell it opens, including Claude Code's |
| Spring Boot | 4.2.x, Maven wrapper (`./mvnw`), package `com.ngl.api` |
| Config | `api/src/main/resources/application.yaml` |
| API port | **8081** locally (`${PORT:8081}`; Render sets `PORT` in production) |
| Database | Postgres 17 in Docker, container `ngl-db`, port **5433**, db/user `ngl` |
| Start database | `docker compose up -d --wait` (has a health check) |
| Run API | `cd api && ./mvnw spring-boot:run` |
| Test API | `cd api && ./mvnw verify` |
| Health | `http://localhost:8081/actuator/health` → `{"status":"UP"}` |
| Frontends | Vite + React + TypeScript + ESLint, `npm ci`, `npm run dev` |

Datasource settings read `DB_URL`, `DB_USER`, `DB_PASSWORD`, falling back to the local
values. The local password in `docker-compose.yml` is for this laptop only.

---

## Settled decisions — don't re-open without asking

| Area | Decision |
|---|---|
| Stack | React + Vite + TS frontends; Java 25 + Spring Boot 4 API; PostgreSQL |
| Hosting | API + Postgres on Render, **Singapore**, Docker. Never the free tier (it sleeps). Frontends on Cloudflare Pages |
| Bot protection | Cloudflare Turnstile, verified server-side |
| Admin login | Google sign-in, only for emails in `reviewers`. Founders keep Google 2-Step Verification on |
| Domains | One registrable domain: site, `admin.` and `api.` subdomains (cookies stay `SameSite=Lax`) |
| Designs | Final. Site: `docs/design/site-reference.html`. Dashboard: inbox split with stage tabs, list, profile with video, form answers, scorecard, founder calls, private note, Reject / Maybe / Shortlist |
| Workflow | GitHub Flow. Squash merges only (merge commits disabled in repo settings). Dependabot monthly: Maven and npm updates grouped for minor and patch; GitHub Actions updates grouped together, majors included |

### Still open (founders decide)

- Notes visible to both founders, or private to each? (Recommended: visible, labelled.)
- Can applicants edit an entry? (Recommended: no in v1.)
- Retention of non-selected applicants' contact details. (Recommended: 6 months after the finale.)
- Final domain name, and the trademark check on the show name.

---

## The database (migration V1 is final on `main`)

Flyway owns the schema. **Never edit a migration that has run on staging or
production.** Until staging exists, V1 may be edited only together with a local reset
(`docker compose down -v && docker compose up -d --wait`). New changes go in `V2__…`.

| Table | Holds | Key rules |
|---|---|---|
| `reviewers` | The two founders | `email` unique and stored lowercase (`CHECK email = lower(email)`) |
| `entries` | One per submission | `unique(season, phone_e164)`; `phone_e164` must match E.164; unique `idempotency_key`; CHECK all four consents true; trimmed-length checks; `ref` like `NGL-000001`; `stage` default `NEW`; `version` for optimistic locking |
| `founder_calls` | `REJECTED` / `MAYBE` / `SHORTLIST` | PK `(entry_id, reviewer_id)` |
| `scores` | Four criteria, 1–5, blank until scored | PK `(entry_id, reviewer_id)` |
| `notes` | One note per founder per entry | PK `(entry_id, reviewer_id)` |
| `audit_events` | Decisions, changes, phone reveals | Keeps `entry_ref` after deletion. `detail` must **never** contain personal data |

`updated_at` is maintained by the `set_updated_at()` trigger. Java must not set it.

Scorecard criteria: **Stage presence, Originality, Audio and video quality, Fits a
one-minute slot.**

Stage rule (one Java method, saved in the same transaction as any call change):
no calls → `NEW`; one call, or both agree → that call; calls disagree → `SCREENED`
(the split-decision banner shows).

Blind scoring: the API returns the other founder's score only once the requesting
founder's four scores are complete.

---

## The entry form

| Field | Required | Rule |
|---|---|---|
| `fullName` | yes | 2–80 chars after trimming |
| `phone` | yes | Normalised to E.164 with libphonenumber before saving |
| `email` | no | Valid, up to 254 chars, stored lowercase |
| `country` | yes | 2–60 chars; default Nepal. The form must send **exactly** one of the names in `PhoneNumbers.REGIONS` (`Nepal`, `India`, `Australia`, `United States`, `United Kingdom`, `UAE`, `Qatar`, `Malaysia`, `South Korea`, `Japan`, `Canada`) or `Other`. Any other text is treated as `Other`, so local-format numbers would be refused |
| `city` | yes | 1–80 chars; Nepali city list when country is Nepal |
| `category` | yes | `standup`, `music`, `dance`, `rap_spoken_word`, `magic`, `impressions`, `odd_skills`, `other` |
| `videoUrl` | yes | https only; exact host allowlist (YouTube, Instagram, TikTok, Facebook); up to 500 chars |
| `socialHandle` | no | Up to 60 chars |
| `actDescription` | yes | Up to 400 chars |
| `liveExperience` | yes | `never`, `few`, `regularly`, `professional` |
| `is18Plus`, `consentOriginalMaterial`, `consentFilming`, `consentContact` | yes, all `true` | Explicit checkboxes. Age is never inferred |
| `idempotencyKey` | yes | UUID generated when the form loads |
| `turnstileToken` | yes, from PR 5 | Verified server-side. Not enforced until PR 5 adds it |
| `website` | must be empty | Honeypot field, hidden from humans |

Set **by the server only**: `season`, `terms_version`, `terms_accepted_at`, `stage`,
`ip_hash`, `ref`, `video_host`, `video_id`, timestamps.

---

## Phase 2 — the submission endpoint (current phase)

`POST /api/v1/entries`, built as five small pull requests.

### Done

**PR 1 — request and validation** (`submission/EntryRequest`, `submission/EntryController`,
`common/ApiExceptionHandler`, `EntryRequestValidationTest`)
- `EntryRequest` is a record with Bean Validation. It is the security wall: only its
  fields can come in.
- **Jackson 3 gotcha (Spring Boot 4):** a missing *primitive* fails the whole request
  body before validation runs. Required booleans are therefore `Boolean` with **both**
  `@NotNull` and `@AssertTrue` (same message), because `@AssertTrue` treats null as valid.
  Never use primitives for request fields that may be absent.
- Error responses: validation failure → `400 {"message": "Some answers need fixing",
  "fields": {"<field>": "<message>", ...}}`, one message per field. Unreadable body →
  `400 {"message": "The form could not be read. Please reload the page and try again."}`,
  and the server logs only the exception's class name, never its message.
- The controller temporarily answers `202 {"status":"valid"}`. PR 3 replaces this.

**PR 2 — phone and video parsing** (`submission/PhoneNumbers`, `submission/VideoLinks`,
`submission/VideoLink`, with tests; dependency libphonenumber 9.0.46)
- `PhoneNumbers.toE164(raw, country)` → `Optional<String>`: static, never throws. Rejects
  letters and anything over 30 chars; country maps to a region, `Other`/unknown → `ZZ`,
  so only `+` numbers parse; requires `isValidNumber`.
- `VideoLinks.parse(url)` → `Optional<VideoLink(platform, id, shortLink)>`: static, never
  throws, never makes a network request. https only (case-insensitive scheme); no
  userinfo, no explicit port, no trailing-dot host; exact host allowlist by set membership.
  `platform` is exactly `youtube`, `instagram`, `tiktok` or `facebook` (matches the
  `entries.video_host` CHECK). `shortLink` is true only for vm./vt.tiktok.com and fb.watch.
  `/embed/` is deliberately unsupported and pinned by a test.

### Next

**PR 3 — saving the entry.** No new migration: the `entries` table already exists in V1.
- Add configuration under `ngl.*` in `application.yaml`: `ngl.season` (`"2026-27"`) and
  `ngl.terms-version` (`"v1.0-2026-09"`), bound to a `@ConfigurationProperties` record.
- JPA entity `Entry` for `entries` and a repository. Map every column explicitly.
  `id`, `ref`, `stage`, `created_at`, `updated_at` are generated by the database: mark them
  so Hibernate never writes them, and read `ref` back after insert. `updated_at` is owned
  by the `set_updated_at()` trigger. `version` is the JPA `@Version`.
- `EntryService` maps `EntryRequest` to `Entry` **field by field** (never bind JSON to the
  entity, never copy with a generic mapper). It trims text fields, lowercases email, calls
  `PhoneNumbers.toE164` and `VideoLinks.parse`, and if either fails returns field errors
  (`phone`: "Enter a valid phone number. If you chose Other, start with + and your country
  code"; `videoUrl`: "Use a link from YouTube, Instagram, TikTok or Facebook") in the same
  400 shape as PR 1.
- Server sets: `season`, `terms_version`, `terms_accepted_at` (now), `video_host`
  (= platform), `video_id`. `ip_hash` stays null until PR 5.
- `shortLink` is **not stored**: the dashboard re-derives it with `VideoLinks.parse` from
  the stored `video_url` when it needs to decide between an inline player and an
  "Open on TikTok/Facebook" button.
- **Re-check lengths after trimming.** `EntryRequest` checks raw text, but V1 checks
  trimmed text (`btrim`), so `" a "` passes Java and fails the database with a 500.
  After trimming, the service checks `fullName` 2–80, `country` 2–60 and `city` 1–80
  and returns field errors. A database CHECK must never be the first to notice.
- **Edit V1** (staging doesn't exist yet) to add `CHECK (email = lower(email))` on
  `entries.email`, then reset the local database
  (`docker compose down -v && docker compose up -d --wait`). The service lowercases;
  the database is the safety net.
- Success: `201 {"ref": "NGL-000001"}`.
- Tests: service mapping (every field lands in the right column; trimming; lowercased
  email), field errors for a bad phone and a bad link, and an integration test that posts
  a valid entry and reads the row back (Testcontainers Postgres).

**PR 4 — duplicates.** Let the database decide: catch the unique violation on
`(season, phone_e164)` → `409 {"message": "Looks like you've already entered with this
number. Email gotlatentnepal@gmail.com if you need to change something."}`; a repeated
`idempotencyKey` → `200` with the original `ref`. Testcontainers test: two identical
submissions at the same moment → exactly one row.

**PR 5 — abuse protection.** Honeypot (`website` filled → fake `201`, nothing saved);
Bucket4j limit per hashed IP (~5/hour → `429`); Turnstile verification (`403`); season
deadline `ngl.submissions-close-at` enforced server-side (`410`). Fill `ip_hash` with
HMAC-SHA256 using `IP_HASH_SALT`.

Response bodies never include stack traces, SQL errors, or constraint names.

## Security — non-negotiable

- Never bind request JSON to an entity. Map an explicit request `record`.
- Validate everything on the server.
- Never fetch a submitted URL from the server.
- Trust `CF-Connecting-IP` only for requests that came through Cloudflare.
- Store IPs only as HMAC-SHA256 with `IP_HASH_SALT`. Never raw.
- Never log request bodies. Exceptions must not leak phone numbers or emails.
- Secrets only in environment variables. Commit `.env.example`, never `.env`.
  `.env.example` is added in PR 5 with the first secrets (`IP_HASH_SALT`,
  `TURNSTILE_SECRET_KEY`).

## Tests that must exist by the end of Phase 2

Phone normalisation, video URL allowlist, validation errors, field-by-field mapping,
the simultaneous-duplicate race, idempotent retry, honeypot, rate limit, Turnstile
failure, closed season.

## Later phases

3 Public website · 4 Admin sign-in · 5 Admin API · 6 Admin dashboard ·
7 Deploy (Render Singapore, Cloudflare Pages) · 8 Launch checks
