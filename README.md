# OfferTrust Backend

Transparent & Verified Recruitment Offer Portal API.

**Stack:** Spring Boot 3.3 · Java 21 · MySQL/MariaDB · JWT · Spring Security · SpringDoc OpenAPI

**Frontend:** [OfferTrust-fe](https://github.com/anuj-labs28/OfferTrust-fe) (`dev` branch)

### Live

| | URL |
| :--- | :--- |
| **App** | http://3.90.226.9/ |
| **Login** | http://3.90.226.9/login |
| **API** | http://3.90.226.9:8081 |
| **Swagger UI** | http://3.90.226.9:8081/swagger-ui/index.html |

---

## Test User Accounts

Created automatically by `DataSeeder` on first startup when the database has no users.

| Role | Email | Password |
| :--- | :--- | :--- |
| **Admin** (Platform Super Admin) | `admin@offertrust.io` | `Admin@123` |
| **Coordinator** (Placement Coordinator) | `coordinator@offertrust.io` | `Coord@123` |
| **HR** (Acme Tech Solutions) | `hr@acmetech.com` | `HrPass@123` |
| **Candidate** (User) | `candidate@offertrust.io` | `Cand@123` |

Also seeded:

- **Company:** Acme Tech Solutions (verified)
- **Offer code:** `OT-2026-DEMO0001` (verified demo offer)
- **Company Admin:** not seeded — register from the frontend

> For testing only. Change passwords before any shared deployment.

### Quick login test

```bash
curl -X POST http://localhost:8081/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@offertrust.io","password":"Admin@123"}'
```

Use the returned `accessToken` as:

```text
Authorization: Bearer <accessToken>
```

---

## How to Run

**Need:** Java 21+, Maven 3.8+, MySQL 8+ / MariaDB

1. Create database `offertrustDB`.
2. Run:

```bash
mvn spring-boot:run
```

Or:

```bash
mvn -DskipTests package
java -jar target/offertrust-backend-1.0.0.jar
```

| URL | Link |
| :--- | :--- |
| API | http://localhost:8081 |
| Swagger UI | http://localhost:8081/swagger-ui/index.html |
| OpenAPI JSON | http://localhost:8081/v3/api-docs |

Default local DB settings are already in `application.properties` (`root` / `root123`). Override with env vars only if your MySQL user/password differ.

To re-seed demo users: empty/recreate the database and restart the app.

---

## How to Use (Testing)

1. Start this backend → start the frontend.
2. Open frontend `/login` and use any test account above.
3. Or call APIs from Swagger with a Bearer token after login.

| Who | What to test |
| :--- | :--- |
| **Admin** | Approve coordinators, manage orgs, analytics, fraud/blacklist |
| **Coordinator** | Verify companies/HR, campus dashboard |
| **HR** | Issue offers, check candidates, verification |
| **Candidate** | Profile, KYC docs, view offers, consent, fraud report |
| **Public** | Verify `OT-2026-DEMO0001` without login |

---

## Product Flow

```text
1. Admin
   └─ Approves Placement Coordinators

2. Coordinator
   └─ Verifies companies / organizations
   └─ Approves HR

3. HR / Company Admin
   └─ Issues offer letters to candidates
   └─ Optional: check candidate offer counts (if consent given)

4. Candidate
   └─ Completes profile + self-verification
   └─ Views offers and manages privacy

5. Public
   └─ Verifies offer with offer code (e.g. OT-2026-DEMO0001)

6. Fraud
   └─ Report → review → blacklist → appeal
```

**Trust chain:** Admin → Coordinator → Company/HR → Candidate offers → Public verify

---

## Main Modules

| Module | Purpose |
| :--- | :--- |
| Auth / IAM | Register, login, JWT |
| Organizations | Company profiles & verification |
| Candidates | Profiles, consent, applications |
| Offers | Offer letters, codes, documents |
| Verification | Coordinator / KYC workflows |
| Dashboard | Transparency & placement analytics |
| Fraud | Reports, blacklist, appeals |
