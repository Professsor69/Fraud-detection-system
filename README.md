# Transaction Fraud Detection System (FraudShield)

A full-stack, real-time **Transaction Fraud Detection System** built with **Java 21**, **Spring Boot 3**, **Spring Data JPA**, **MySQL 8 / H2**, **Spring Security**, **AES-256-GCM** encrypted financial storage, **React 18**, **Tailwind CSS**, and **Thymeleaf**.

---

## Tech Stack

- **Backend:** Java 21, Spring Boot 3.3.1 (`Controller → Service → Repository`), Spring Web, Spring Data JPA, Spring Security, Bean Validation
- **Database:** MySQL 8.4 (production profile / Docker Compose) & H2 in `MODE=MySQL` (zero-config local dev & automated tests)
- **Security & Cryptography:** BCrypt password hashing, Role-Based Access Control (`ROLE_USER`, `ROLE_ADMIN`), AES-256-GCM (`AES/GCM/NoPadding`) column-level encryption via JPA `AttributeConverter`
- **Frontend:** Thymeleaf server-side templates (`/` shell + `/admin/audit-report` compliance view) + React 18 & Tailwind CSS dashboard

---

## Key Features

- **Real-Time Rule-Based Fraud Detection Engine (`FraudDetectionEngine`)**:
  - **Speed:** Sliding-window transaction velocity burst detection (`VELOCITY_BURST`) and Haversine-based impossible physical travel detection (`IMPOSSIBLE_TRAVEL_SPEED` in km/h).
  - **Amount:** Configurable `HIGH_AMOUNT` & `CRITICAL_AMOUNT` thresholds plus dynamic per-user historical spend spike detection (`AMOUNT_SPIKE`).
  - **Location:** Country normalization & foreign location risk scoring (`FOREIGN_LOCATION`) and configurable high-risk jurisdiction matching (`HIGH_RISK_JURISDICTION`).
  - **Watchlist / Blocklist (`WatchlistService`):** Real-time matching against blocked IP addresses, merchants, card numbers/last-4, and locations (`WATCHLIST_HIT`).
- **AES-256-GCM Encrypted Financial Storage**:
  - Sensitive fields (`card_number`, `account_number`, `merchant_name`, `ip_address`, `phone_number`) are encrypted at rest with a fresh 12-byte `SecureRandom` IV and 128-bit GCM authentication tag per record via `EncryptedStringConverter` + `AesEncryptionService`.
  - REST responses return masked values (e.g., `****-****-4242`).
- **Sub-20ms Median API Latency & Live Telemetry**:
  - Indexed SQL tables (`idx_txn_user_time`, `idx_txn_status`, `idx_txn_timestamp`, `idx_audit_timestamp`) and a lock-free ring-buffer `LatencyMetricsFilter` + `LatencyMetricsService` tracking live median (p50) and p95 latency.
- **Admin Operations Center, Account Security & User Appeals**:
  - Live transaction monitoring with multi-field search, status/appealed filters, and manual `Approve` / `Flag` review.
  - Visual analytics for verdict distribution, risk score buckets, triggered rule frequency, and top locations.
  - Account freeze/unfreeze controls (`POST /api/admin/users/{id}/lock`) enforced at both login and transaction submission.
  - User verification appeal workflow (`POST /api/transactions/{id}/dispute`) for flagged or pending transactions.
  - Immutable audit logging for logins, evaluations, reviews, rule updates, watchlist changes, account locks, and simulations.
  - RFC-4180 CSV exports for transactions and audit logs, plus a printable server-rendered Thymeleaf compliance report (`/admin/audit-report`).

---

## REST API & View Endpoints

| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/` | Public | Thymeleaf + React main application |
| `GET` | `/admin/audit-report` | `ADMIN` | Server-rendered Thymeleaf compliance & audit report |
| `POST` | `/api/auth/register` | Public | Register user account |
| `POST` | `/api/auth/login` | Public | Session login (Spring Security) |
| `GET` | `/api/auth/me` | Authenticated | Current user profile |
| `PUT` | `/api/user/profile` | `USER`, `ADMIN` | Update profile & password |
| `POST` | `/api/transactions/request` | `USER`, `ADMIN` | Submit & evaluate transaction in real time |
| `GET` | `/api/transactions/my-history` | `USER`, `ADMIN` | User's transaction history |
| `POST` | `/api/transactions/{id}/dispute` | `USER`, `ADMIN` | Submit verification appeal on flagged/pending txn |
| `GET` | `/api/dashboard/summary` | `USER`, `ADMIN` | Scoped KPI summary |
| `GET` | `/api/dashboard/metrics` | `USER`, `ADMIN` | Live API median/p95 latency & check metrics |
| `GET` | `/api/admin/transactions` | `ADMIN` | Search & filter transactions (`status`, `query`, `minRisk`, `disputedOnly`) |
| `POST` | `/api/admin/transactions/{id}/review` | `ADMIN` | Approve or flag transaction with audit note |
| `POST` | `/api/admin/transactions/random` | `ADMIN` | Generate & evaluate a simulated transaction |
| `GET` | `/api/admin/transactions/export` | `ADMIN` | Download transactions CSV |
| `GET` | `/api/admin/analytics` | `ADMIN` | Status, risk bucket, rule hit, and location analytics |
| `GET` | `/api/admin/audit-logs` | `ADMIN` | Filterable security & decision audit logs |
| `GET` | `/api/admin/audit-logs/export` | `ADMIN` | Download audit logs CSV |
| `GET`/`PUT` | `/api/admin/rules` | `ADMIN` | View or update fraud rule thresholds |
| `POST` | `/api/admin/simulate` | `ADMIN` | Run load & precision benchmark (`count=200` / `500`) |
| `GET`/`POST` | `/api/admin/watchlist` | `ADMIN` | List or add IP/Card/Merchant/Location blocklist rules |
| `PATCH`/`DELETE` | `/api/admin/watchlist/{id}` | `ADMIN` | Toggle or delete watchlist entry |
| `GET` | `/api/admin/users` | `ADMIN` | List users with transaction & flagged counts |
| `POST` | `/api/admin/users/{id}/lock` | `ADMIN` | Freeze or unfreeze a user account |

---

## Project Structure

```text
├── frontend/                         # React 18 + Tailwind + Vite source (builds to static/assets/)
├── src/main/java/com/example/fraud/
│   ├── config/                       # SecurityConfig, DataInitializer, LatencyMetricsFilter
│   ├── controller/                   # Auth, User, Transaction, Dashboard, Admin, Page (Thymeleaf)
│   ├── dto/                          # Request/Response DTOs (masked financial fields)
│   ├── model/                        # User, Transaction, AuditLog, FraudRuleConfig, WatchlistEntry
│   ├── repository/                   # Indexed Spring Data JPA repositories
│   ├── security/                     # AesEncryptionService & EncryptedStringConverter
│   └── service/                      # FraudDetectionEngine, GeoLocationService, TransactionService,
│                                     # WatchlistService, CsvExportService, FraudSimulationService,
│                                     # AuditLogService, LatencyMetricsService
├── src/main/resources/
│   ├── templates/                    # Thymeleaf templates (index.html, admin-audit.html)
│   ├── static/assets/                # Compiled React + Tailwind bundle (app.js, app.css)
│   ├── application.properties        # Default config (H2 in MySQL compatibility mode)
│   └── application-mysql.properties  # Production MySQL 8 profile
└── docker-compose.yml                # MySQL 8.4 container for local MySQL runs
```

---

## Running Locally

### 1. Zero-Config Quickstart (H2 in MySQL Mode)

```bash
mvn spring-boot:run
```
Open `http://localhost:8080`.

Default seeded accounts (password: `password123`):
- **Admin:** `admin@example.com`
- **User (USA):** `alice@example.com`
- **User (Canada):** `bob@example.com`

### 2. Running with MySQL 8

Start MySQL via Docker Compose:
```bash
docker compose up -d
```
Run Spring Boot with the `mysql` profile:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```
Override the AES encryption passphrase in production:
```bash
export FRAUD_AES_KEY="your-strong-secret-passphrase"
```

### 3. Rebuilding the React Frontend (Optional)

```bash
cd frontend
npm install
npm run build
```

### 4. Running Tests & Benchmarks

```bash
mvn test
```

Verified `mvn test` suite results (12/12 tests passing):
- **AES-256-GCM Verification:** Raw JDBC query confirms `ENC::...` ciphertext at rest and GCM tag rejection on tampered payloads.
- **API Latency Benchmark (60 requests post-warmup):** **5.41 ms median**, **6.88 ms p95**.
- **Simulated Workload Benchmark (200 transactions):** **93.75% precision**, **100.00% recall**, **96.77% F1**, **0.009 ms median check latency** (**0.062 ms p95**).
