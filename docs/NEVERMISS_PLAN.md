# NeverMiss: Final Project Plan and Roadmap

> Version 1.0, 12 December 2026. This is the single source of truth for the project.
> It replaces the MailPilot master plan and overrides the v2 design documents where they differ.

**Assumptions:** one student developer, 10 to 12 hours a week, starting 14 December 2026.

## Contents

1. [Project overview](#1-project-overview)
2. [Scope](#2-scope)
3. [Technology stack](#3-technology-stack)
4. [Architecture](#4-architecture)
5. [Google sign-in and Gmail connection](#5-google-sign-in-and-gmail-connection)
6. [Email sync](#6-email-sync)
7. [AI pipeline](#7-ai-pipeline)
8. [Tasks](#8-tasks)
9. [Drafts, approval and sending](#9-drafts-approval-and-sending)
10. [Database](#10-database)
11. [API](#11-api)
12. [Frontend](#12-frontend)
13. [Security and privacy](#13-security-and-privacy)
14. [Testing](#14-testing)
15. [Deployment and operations](#15-deployment-and-operations)
16. [Roadmap](#16-roadmap)
17. [Risks and open checks](#17-risks-and-open-checks)

---

## 1. Project overview

**NeverMiss** is an AI email assistant that makes sure commitments in your inbox do not get lost. It reads your Gmail Inbox, turns requests and deadlines into tasks, drafts replies, and sends a reply only after you approve it.

**Core principle:** the AI proposes, you decide, the backend executes and records.

### Problem

- Deadlines and requests get buried in email threads.
- Writing replies takes time.
- Chatbot summaries are not actionable and cannot be checked.

### Users

| User | Need |
|---|---|
| Student or intern (primary) | Track deadlines from professors, recruiters and teammates |
| Freelancer | Turn client requests into tasks and reply quickly |
| Busy professional | See what needs action |

### What makes it different

- Every extracted task shows the sentence it came from.
- Email text is treated as untrusted input.
- The AI has no tools and cannot send anything.
- An uncertain send is never repeated automatically.

### User journey

1. Sign in with Google.
2. Connect Gmail and accept the AI data disclosure.
3. New Inbox mail appears within about 5 minutes and is analysed.
4. Review tasks: overdue, today, upcoming, no date, suggested.
5. Open an email, ask for a reply draft, edit it.
6. Review the exact message and approve it.
7. Disconnect or delete your data at any time.

---

## 2. Scope

### In the MVP

- Google sign-in
- Gmail connection and Inbox sync
- AI analysis: category, priority, summary, tasks, deadlines
- Task list and dashboard
- Reply drafts with tone selection
- Human-approved sending
- Retention, disconnect, account deletion, activity log

### After the MVP

Calendar and meeting proposals, Pub/Sub push, durable job queue, attachments, a second LLM provider, semantic search, multiple languages.

### Never

The AI sending or changing anything without your approval.

### Targets

| Target | Value (p95 where timed) |
|---|---|
| New mail visible | 5 minutes or less |
| Analysis after ingestion | 2 minutes or less |
| Draft generation | 30 seconds or less |
| Audience | You and listed test users |

---

## 3. Technology stack

| Layer | Choice |
|---|---|
| Language | Java 25 |
| Framework | Spring Boot 4.2.x (MVC, Security, OAuth2 Client, Data JPA, Validation, Actuator) |
| Build | Maven with wrapper |
| Database | PostgreSQL 18, Flyway, `ddl-auto=validate` |
| Frontend | React 19, TypeScript, Vite, Tailwind 4, React Router 7, TanStack Query, React Hook Form, Zod |
| Google | Gmail API, official Java client |
| AI | Gemini behind an `LlmClient` interface; `FakeLlmClient` for tests |
| Libraries | Tink (encryption), Jsoup (HTML to text), JSON Schema validator, Resilience4j |
| Tests | JUnit 5, Testcontainers, WireMock, ArchUnit, Vitest, Playwright |
| Deployment | Docker Compose, Caddy, one small VPS, GitHub Actions |

Not used: Redis, Kafka, RabbitMQ, microservices.

[Spring Boot 4.2 is supported to 31 December 2027](https://tecadmin.net/software/spring-boot/). Take the newest 4.2 patch when you generate the project.

---

## 4. Architecture

A **modular monolith** (one Spring Boot application, one instance), a React SPA served from the same origin, and PostgreSQL.

```mermaid
flowchart LR
  SPA[React SPA] -- HTTPS + session cookie --> API[REST API]
  API --> APP[Spring Boot modules]
  LOOPS[Scheduled loops] --> APP
  APP --> DB[(PostgreSQL)]
  APP --> OAUTH[Google OAuth]
  APP --> GMAIL[Gmail API]
  APP --> LLM[LLM API]
```

### Modules

```
com.nevermiss
├── config      beans, executors, scheduling, single-instance guard
├── security    filter chain, CSRF, current user
├── common      errors, ids, clock, encryption, hashing
├── user        profile, settings, disclosure, deletion
├── google      sign-in, Gmail connection, tokens, scope checks
├── email       Gmail gateway, sync, parsing
├── ai          LLM client, prompts, schemas, validators
├── workflow    analysis worker: connects ai and task
├── task        tasks, dedupe, due dates
├── draft       reply generation and editing
├── approval    approval states, send executor, reconciler
├── audit       append-only activity log
└── retention   purge and deletion
```

### Dependency rules (enforce with ArchUnit from M3)

- Controller → service → repository. No skipping layers.
- `ai` depends only on `common`.
- `workflow` calls `ai`, then passes the validated result to `task`.
- `draft` calls `approval`, never the reverse.
- Only `approval` may create or send Gmail drafts.
- External systems sit behind interfaces (`GmailGateway`, `LlmClient`).

### Background loops

Work state lives in database rows, so a restart resumes where it stopped.

| Loop | Runs | Does |
|---|---|---|
| Sync scheduler | every 30 s; each account every 2 min | Fetches Inbox changes |
| Analysis worker | every 10 s, up to 5 emails | Analyses pending emails |
| Send reconciler | every 60 s | Resolves uncertain sends |
| Retention | nightly | Purges old content |

Rules:

- Claim work in a short transaction, call the external service outside any transaction, then save in a second short transaction.
- Each claim has a lease and a new token. Save results only if the token still matches.
- A PostgreSQL advisory lock, held on a dedicated connection, allows only one instance to run the loops. If the connection drops, stop the loops.

---

## 5. Google sign-in and Gmail connection

Two separate flows.

| | Sign-in | Gmail connection |
|---|---|---|
| Purpose | Identify the user | Access the mailbox |
| Scopes | `openid email profile` | `gmail.readonly`, later `gmail.compose` |
| Result | Session cookie | Encrypted refresh token |
| Redirect URI (local) | `http://localhost:8080/login/oauth2/code/google` | `http://localhost:8080/api/v1/google/callback` |

- Request `gmail.readonly` when the user connects, and `gmail.compose` at the first send.
- Verify `state` (bound to the session, single use, 10 minutes) and use PKCE.
- Store the scopes from the token response. Replace the old set; do not merge.
- Take the mailbox address from `users.getProfile`. A reconnect must use the same address.
- Never overwrite a stored refresh token with nothing.
- On `invalid_grant`, mark the account `NEEDS_REAUTH`. Reconnect with `prompt=consent` and require a new refresh token.
- Encrypt refresh tokens with AES-GCM (Tink). Keep access tokens in memory only.
- Disconnect revokes at Google, then deletes tokens and optionally data.

Account states: `ACTIVE`, `NEEDS_REAUTH`, `DISCONNECTED`.

**Testing mode:** [up to 100 listed test users, and Gmail authorization expires after 7 days](https://support.google.com/cloud/answer/15549945?hl=en). Weekly reconnect is normal. A public launch would need restricted-scope verification and a security assessment, which is out of scope.

---

## 6. Email sync

The MVP stores **Inbox mail only**.

**Full sync**

1. Read the current history ID with `users.getProfile`.
2. List `INBOX` messages from the last 30 days, following every page, up to the 500 newest. Show this limit in the UI.
3. Fetch each message, convert to safe plain text, insert with `ON CONFLICT DO NOTHING`.
4. Save the history ID.

**Incremental sync**

- Call `history.list` with no label filter.
- Handle messages added, messages deleted, labels added and labels removed. Filter for Inbox in code.
- Advance the history ID only after every page is saved.
- On HTTP 404, run the full sync again. [Google notes history can expire sooner than a week](https://developers.google.com/workspace/gmail/api/guides/sync).

A deleted message loses its stored content; its tasks remain. To draft a reply, fetch the thread live so your earlier sent messages are included.

**Errors:** 401 refresh once and retry; 429 and 5xx back off (30 s doubling, maximum 15 minutes); `invalid_grant` stops syncing for that account.

---

## 7. AI pipeline

**The LLM reads and suggests. Java decides and acts.**

1. Check the user accepted the disclosure and analysis is enabled.
2. Clean the email: HTML to text, remove hidden text, quotes and signatures, truncate.
3. Skip newsletters and no-reply mail by rules, with no LLM call.
4. Make one analysis call with structured output and no tools.
5. Validate against the JSON schema (up to 2 repair retries).
6. Run Java validators.
7. Save the analysis, then create tasks.

### Output shape

```json
{
  "category": "ACADEMIC",
  "priority": "HIGH",
  "summary": "Professor asks for the project report by 18 Dec.",
  "needsReply": true,
  "tasks": [{
    "title": "Submit project report",
    "responsible": "RECIPIENT",
    "dueText": "by 18 Dec",
    "dueDate": "2026-12-18",
    "dueTime": null,
    "confidence": 0.93,
    "evidenceQuote": "please submit the report by 18 Dec"
  }]
}
```

### Validators

- The evidence quote must appear in the email, or the task is dropped.
- Relative dates are resolved in Java from the received time and the user's time zone.
- Only tasks for the recipient become your tasks.
- Enforce enums, lengths and a maximum of 10 tasks.
- Confidence is only a hint; the model reports it about itself.

### Limits and failures

- Daily token cap per user.
- 4 attempts, then `FAILED` with a manual retry button.
- When consent is given or analysis is re-enabled, set blocked emails back to `PENDING`.
- Store prompt version, schema version and model with each result.

Analysis states: `PENDING`, `IN_PROGRESS`, `DONE`, `FAILED`, `SKIPPED`, `BLOCKED_NO_CONSENT`.

**Privacy:** [Gemini's unpaid tier uses submitted content to improve Google's products, and humans may review it](https://ai.google.dev/gemini/terms). Use synthetic mail until you are on a paid tier and have read its terms.

---

## 8. Tasks

States: `SUGGESTED`, `OPEN`, `DONE`, `DISMISSED`.

- A first analysis creates `OPEN` tasks; confidence below 0.5 creates `SUGGESTED`.
- Deadlines are `NONE`, `DATE` or `DATETIME`. A date-only deadline is never converted to midnight UTC.
- AI task key: `sha256(user, account, thread or email, normalised title, due value)`.
- Re-analysing an email: match tasks by overlapping evidence quote first. Unmatched items are only `SUGGESTED`.
- A changed deadline creates a suggestion linked to the old task. User tasks are never edited by the AI.
- Dismissed and done tasks keep their key, so they do not return.
- Manual tasks are never deduplicated.

---

## 9. Drafts, approval and sending

### Drafting

- A separate LLM call, made only when you ask.
- Tone: formal, friendly, concise or neutral.
- The server sets recipients, subject and threading headers.
- Missing information is marked `[[ASK: ...]]` and blocks sending.
- Drafts idle for 30 days expire.

### Approval

1. **Request send** freezes the message and its hash.
2. You see the exact recipients, subject and body, with warnings.
3. **Approve** sends an `Idempotency-Key` and the hash. The server rechecks account, scope, hash, expiry and recipients.
4. The executor creates a Gmail draft, saves its ID, then sends it.

Editing the draft cancels the pending request. Approval expires after 72 hours.

### Send states

```mermaid
stateDiagram-v2
  [*] --> PENDING_APPROVAL
  PENDING_APPROVAL --> REJECTED: rejected or edited
  PENDING_APPROVAL --> EXPIRED: 72 hours
  PENDING_APPROVAL --> EXECUTING: approved
  EXECUTING --> EXECUTED: Gmail 2xx
  EXECUTING --> FAILED: definitely not sent
  EXECUTING --> UNKNOWN_OUTCOME: timeout, 5xx or crash
  UNKNOWN_OUTCOME --> EXECUTED: found in Sent
  UNKNOWN_OUTCOME --> NEEDS_USER_REVIEW: unresolved after 20 minutes
  NEEDS_USER_REVIEW --> EXECUTED: user confirms
  NEEDS_USER_REVIEW --> CLOSED_UNCONFIRMED: user closes or 14 days
```

### Reliability rules

- **Never resend automatically after an uncertain result.**
- No saved Gmail draft ID means send was never called: mark `FAILED`.
- Reconcile by searching Sent for the `X-NeverMiss-Action-Id` header after 1, 2, 5 and 10 minutes.
- Treat an action stuck in `EXECUTING` for 5 minutes as `UNKNOWN_OUTCOME`.
- Rate-limit rejections (429) may retry up to 3 times.
- To send again: close the old action, delete its Gmail draft, warn about duplicates, and require a new approval. If the old draft is already gone, say the mail may have been sent.
- Before building the message, reject header injection, invalid or duplicate recipients and oversized content.

---

## 10. Database

### Tables

| Table | Holds | Key rule |
|---|---|---|
| `users` | identity, status, disclosure acceptance | unique `google_sub` |
| `user_settings` | time zone, tone, retention | one per user |
| `connected_accounts` | mailbox, scopes, encrypted token | unique `(user_id, google_email)` |
| `sync_states` | history ID, lease, backoff | one per account |
| `email_threads` | Gmail threads | unique `(account_id, gmail_thread_id)` |
| `emails` | message, `in_inbox`, analysis state | unique `(account_id, gmail_message_id)` |
| `email_analyses` | validated AI result | one per email |
| `tasks` | task, due fields, dedupe key | unique `(user_id, dedupe_key)` |
| `task_sources` | task to email evidence | key `(task_id, email_id)` |
| `email_drafts` | editable replies | versioned |
| `pending_actions` | frozen send requests | one open send per draft |
| `audit_logs` | events, no content | insert-only for the app |
| `llm_usage_daily` | token counts | key `(user_id, day)` |

### Rules

- UUIDv7 keys (audit uses BIGINT). All instants are `timestamptz` in UTC.
- Composite foreign keys tie every row to the right user and account.
- Add `UNIQUE (id, user_id)` on tasks and `UNIQUE (id, account_id, user_id)` on drafts.
- Scheduling columns are `NOT NULL`: `now()` for due times, `-infinity` for leases.
- Drafts cascade with their email. `pending_actions` uses `ON DELETE SET NULL (draft_id)`.
- `audit_logs.user_id` has no foreign key; a maintenance role anonymises it.

### Retention

| Data | Kept |
|---|---|
| Email body, AI analysis, evidence quotes | 30 days (user setting) |
| Email metadata | 180 days |
| Send payload | 30 days after a final state |
| Tasks | Until deleted; done or dismissed for 180 days |
| Audit log | 1 year |

**Account deletion:** stop sync, analysis and sends immediately, expire pending actions, revoke Google access, then delete all data after 7 days.

### Migrations

`V1` users → `V2` audit → `V3` accounts and sync → `V4` threads and emails → `V5` analysis and usage → `V6` tasks → `V7` drafts → `V8` pending actions → `V9` retention indexes.

---

## 11. API

Base path `/api/v1`. JSON, session cookie, CSRF header on writes. Another user's resource returns 404.

| Area | Endpoints |
|---|---|
| Auth | `GET /auth/me` · `POST /auth/logout` |
| User | `GET, PUT /users/me/settings` · `POST /users/me/llm-disclosure` · `DELETE /users/me` · `POST /users/me/cancel-deletion` |
| Gmail | `POST /google/connect` · `GET /google/callback` · `GET /accounts` · `DELETE /accounts/{id}` |
| Sync | `POST /accounts/{id}/sync` · `GET /accounts/{id}/sync-status` |
| Email | `GET /emails` · `GET /emails/{id}` · `POST /emails/{id}/analysis` |
| Tasks | `GET, POST /tasks` · `PATCH, DELETE /tasks/{id}` |
| Drafts | `POST /emails/{id}/drafts` · `GET, PUT /drafts/{id}` · `POST /drafts/{id}/request-send` |
| Approvals | `GET /approvals` · `GET /approvals/{id}` · `POST /approvals/{id}/approve`, `/reject`, `/mark-sent`, `/close`, `/resend` |
| Activity | `GET /audit` |

---

## 12. Frontend

| Page | Route | Milestone |
|---|---|---|
| Login | `/login` | M1 |
| Settings | `/settings` | M1 onwards |
| Inbox and email detail | `/inbox`, `/inbox/:id` | M3 |
| Dashboard and tasks | `/`, `/tasks` | M5 |
| Drafts | `/drafts` | M6 |
| Approvals | `/approvals` | M7 |
| Activity | `/activity` | M7 |

- Clean productivity style, light and dark, responsive, keyboard friendly.
- AI content is labelled "Suggested by AI" and shows its evidence.
- Render email as plain text. Never use `dangerouslySetInnerHTML`.
- Every list has loading, empty and error states.
- Approvals are never optimistic.

---

## 13. Security and privacy

- HttpOnly, Secure, SameSite=Lax session cookie. CSRF enabled. No CORS in production.
- Every query is scoped by user.
- Tokens are encrypted. Bodies, tokens and prompts never appear in logs.
- Email content is untrusted: no tools, strict schema, evidence check, human approval.
- The app never fetches links found in email.
- Rate limits and a monthly LLM budget cap.
- Secrets stay out of Git; CI runs `gitleaks` and dependency checks.
- HTTPS with HSTS and a content security policy.

---

## 14. Testing

| Level | Covers |
|---|---|
| Unit | validators, date rules, dedupe, state machine |
| Repository | constraints and migrations on real PostgreSQL |
| Integration | Gmail, OAuth and LLM failures with WireMock and fakes |
| Architecture | module rules with ArchUnit |
| End to end | main journeys with Playwright |

Must-pass tests:

1. User A cannot read user B's data.
2. Ten sync runs create no duplicate emails.
3. A crash during analysis does not lose the email.
4. Re-analysis creates no new open task.
5. Hostile emails cannot cause a send or add a recipient.
6. Ten parallel approvals send once.
7. A send timeout never causes a second send.
8. Deletion leaves no content rows.

CI never uses a real mailbox or a real model.

---

## 15. Deployment and operations

- **Environments:** local (Docker PostgreSQL, fake LLM) and production (VPS). Separate Google projects: `nevermiss-dev`, `nevermiss-prod`.
- **Containers:** Caddy (TLS, SPA, `/api` proxy), application, PostgreSQL (port not exposed).
- **CI/CD:** tests on every pull request; build and deploy from `main` after manual approval.
- **Backups:** nightly encrypted `pg_dump` off the server; monthly restore test.
- **Monitoring:** health check, oldest pending analysis, count of uncertain sends.

Environment variables:

```
SPRING_PROFILES_ACTIVE
DB_URL, DB_USER, DB_PASSWORD
GOOGLE_CLIENT_ID, GOOGLE_CLIENT_SECRET
TOKEN_ENC_KEYSET
LLM_PROVIDER, GEMINI_API_KEY
LLM_DAILY_TOKEN_CAP_PER_USER, LLM_MONTHLY_BUDGET_USD
APP_BASE_URL
```

Repository layout: `backend/`, `frontend/`, `docs/`, `deploy/`, `.github/workflows/`.

---

## 16. Roadmap

28 weeks, plus a 6-week buffer. **M5 is the first useful release.**

| Milestone | Dates | Weeks |
|---|---|---|
| M0 Setup | 14 to 20 Dec 2026 | 1 |
| M1 Sign-in | 21 Dec 2026 to 10 Jan 2027 | 3 |
| M2 Connect Gmail | 11 to 31 Jan 2027 | 3 |
| M3 Sync and inbox | 1 to 28 Feb 2027 | 4 |
| M4 Analysis | 1 to 28 Mar 2027 | 4 |
| M5 Tasks | 29 Mar to 18 Apr 2027 | 3 |
| M6 Drafts | 19 Apr to 2 May 2027 | 2 |
| M7 Approve and send | 3 to 30 May 2027 | 4 |
| M8 Ship | 31 May to 27 Jun 2027 | 4 |
| Buffer | 28 Jun to 8 Aug 2027 | 6 |

### M0: Setup
**Learn:** Git, Docker basics.
- [ ] Create the `nevermiss` repository and layout
- [ ] Install JDK 25, Docker, Node LTS
- [ ] Create a separate Google test account and about 30 synthetic emails
- [ ] Create the `nevermiss-dev` Google Cloud project in Testing mode
- [ ] Add this file to `docs/`; note exam weeks and adjust dates

**Done when:** a clean clone builds and secrets cannot be committed.

### M1: Sign-in
**Learn:** OAuth 2.0, OpenID Connect, Spring Security, CSRF, Flyway.
- [ ] Spring Boot skeleton, error format, request IDs
- [ ] PostgreSQL, `V1`, `V2`, Testcontainers
- [ ] Google sign-in, sessions, settings
- [ ] React shell and login page
- [ ] CI pipeline

**Done when:** you can sign in and out, and cross-user reads return 404.

### M2: Connect Gmail
**Learn:** refresh tokens, PKCE, authenticated encryption.
- [ ] `V3`, connect and callback flow
- [ ] Encrypted token storage and refresh
- [ ] Reconnect banner, disconnect and revoke

**Done when:** you can revoke at Google and reconnect successfully.

### M3: Sync and inbox
**Learn:** Gmail API, MIME, history sync, leases.
- [ ] `V4`, gateway, parser, HTML sanitiser
- [ ] Full and incremental sync with pagination
- [ ] Single-instance guard
- [ ] Inbox and email detail pages
- [ ] Deletion path for email data

**Done when:** 10 repeat syncs add no duplicates, and archive and delete show correctly.

### M4: Analysis
**Learn:** structured LLM output, JSON Schema, prompt injection.
- [ ] `V5`, `LlmClient`, fake and Gemini adapters
- [ ] Disclosure and consent screen
- [ ] Analysis worker in `workflow`, validators, token cap
- [ ] Hostile-email test set

**Done when:** an email still finishes after the app is killed mid-analysis.

### M5: Tasks (first useful release)
**Learn:** `java.time`, deduplication.
- [ ] `V6`, task creation and matching rules
- [ ] Date resolution tests
- [ ] Dashboard and task pages

**Done when:** re-analysis creates no new open task and date-only deadlines stay on their day.

### M6: Drafts
**Learn:** email reply headers, prompting for writing.
- [ ] `V7`, reply context and generation
- [ ] Editor with tone, versioning and `[[ASK]]` highlighting

**Done when:** the model cannot change recipients.

### M7: Approve and send
**Learn:** state machines, idempotency, locking.
- [ ] `V8`, frozen payload and approval
- [ ] Executor, reconciler, review screen
- [ ] Activity page

**Done when:** 10 parallel approvals send once and a timeout never resends.

### M8: Ship
**Learn:** Linux, Caddy, GitHub Actions, backups.
- [ ] `V9`, retention and account deletion
- [ ] Rate limits and security review
- [ ] Deploy, monitoring, backups
- [ ] README, screenshots, short demo video

**Done when:** a backup restores and deletion leaves no content rows.

---

## 17. Risks and open checks

| Risk | Response |
|---|---|
| Gmail access expires weekly | Build reconnect early; reconnect before demos |
| Public launch needs verification and assessment | Keep it a portfolio and test-user project |
| Timeline slips | Cut polish first; stop at M5 if needed |
| Private mail reaches a free LLM tier | Synthetic mail only until billing is on |
| Hallucinated tasks or dates | Evidence check and Java date rules |
| Duplicate send | Frozen payload, idempotency, no automatic resend |

Verify with a real test account:

- [ ] M2: scopes returned after unticking and re-granting
- [ ] M2: current refresh token limits on Google's OAuth page
- [ ] M3: history records for archive, delete and move back to Inbox
- [ ] M7: a sent draft cannot be sent twice, and Gmail keeps the custom header

Service prices have not been checked. Set a billing alert before enabling any paid service.
