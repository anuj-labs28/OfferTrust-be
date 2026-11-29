# OfferTrust Backend (`OfferTrust-be`)

Transparent and Verified Recruitment Offer Portal — Spring Boot 3.3, Java 21, MySQL/MariaDB, JWT, Spring Security, SpringDoc OpenAPI.

## Setup & Run

### Prerequisites

- Java 21+
- Maven 3.8+
- MySQL 8+ or MariaDB 10.5+

### Database

```sql
CREATE DATABASE offertrustDB CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### Configuration

Defaults are in `src/main/resources/application.properties`. Override with env vars as needed:

| Variable | Default | Description |
| :--- | :--- | :--- |
| `PORT` | `8081` | HTTP port |
| `DATABASE_URL` | `jdbc:mysql://localhost:3306/offertrustDB?...` | JDBC URL |
| `DB_USERNAME` | `root` | DB user |
| `DB_PASSWORD` | `root123` | DB password |
| `JWT_SECRET` | (dev default in properties) | Base64-encoded HMAC secret |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173,...` | Allowed frontend origins |

### Run

```bash
# from repo root (dev branch has the application code)
mvn spring-boot:run
```

Or:

```bash
mvn -DskipTests package
java -jar target/offertrust-backend-1.0.0.jar
```

- API base: `http://localhost:8081`
- Swagger UI: `http://localhost:8081/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8081/v3/api-docs`

On first start with an empty `users` table, `DataSeeder` creates demo users, Acme Tech org, and one verified offer.

## Reference User Accounts

| Role | Email | Password |
| :--- | :--- | :--- |
| Platform Super Admin (`PLATFORM_ADMIN`) | `admin@offertrust.io` | `Admin@123` |
| Placement Coordinator (`PLACEMENT_COORDINATOR`) | `coordinator@offertrust.io` | `Coord@123` |
| HR — Acme Tech Solutions (`HR`) | `hr@acmetech.com` | `HrPass@123` |
| Candidate (`CANDIDATE`) | `candidate@offertrust.io` | `Cand@123` |

Seeded extras:

- Organization: **Acme Tech Solutions** (status `VERIFIED`)
- Offer code: **`OT-2026-DEMO0001`** (status offered + verified)
- Company Admin is **not** seeded — register via the frontend `/register` flow

> Demo passwords are for local/demo only. Rotate them before any shared deployment.

To re-seed from scratch: empty/recreate the database and restart the app (seeder only inserts the full demo set when `users` count is `0`).

## How to Use (API + product)

1. Start this backend, then start [`OfferTrust-fe`](https://github.com/anuj-labs28/OfferTrust-fe).
2. Open the frontend, sign in with a reference account, or call `POST /api/v1/auth/login` with the same credentials.
3. Explore role-specific APIs under `/api/v1/...` (see Swagger).
4. Public offer check: verify code `OT-2026-DEMO0001` via the public verify endpoint / landing page.

### Typical login request

```bash
curl -X POST http://localhost:8081/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@offertrust.io","password":"Admin@123"}'
```

Use the returned `accessToken` as `Authorization: Bearer <token>` on protected routes.

## Project Flow

```text
1. PLATFORM_ADMIN
   └─ Reviews & approves Placement Coordinator applications

2. PLACEMENT_COORDINATOR
   └─ Verifies organizations / companies
   └─ Approves HR (and related campus–company linkage)

3. COMPANY_ADMIN / HR
   └─ Issues offer letters to candidates
   └─ Optionally checks candidate active-offer counts (consent-gated)
   └─ Helps verify candidate documents where applicable

4. CANDIDATE
   └─ Completes profile + KYC / self-verification documents
   └─ Manages consent (HR offer-count check, compensation visibility)
   └─ Views offers issued to them

5. PUBLIC
   └─ Verifies authenticity of an offer using offer code (e.g. OT-2026-DEMO0001)

6. FRAUD / BLACKLIST
   └─ Users report suspected fraud → review → blacklist → appeals
```

Trust chain:

**Admin → Coordinator → Company/HR → Candidate offers → Public verify**

## Modules (high level)

| Area | Purpose |
| :--- | :--- |
| IAM / Auth | Register, login, JWT access + refresh |
| Organizations | Company profiles, verification status |
| Candidates | Profiles, consent, applications |
| Offers | Offer letters, codes, verification status, document storage |
| Verification | Coordinator / document / self-verification workflows |
| Dashboard | Transparency & placement analytics |
| Fraud | Reports, blacklist, appeals |

## Related Repo

- Frontend: https://github.com/anuj-labs28/OfferTrust-fe (`dev` branch)
