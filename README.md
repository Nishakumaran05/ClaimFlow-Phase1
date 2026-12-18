# ClaimFlow — Suvidha Assure Claims Management System

## Local Setup & Verification (MySQL 8.4 + Flyway + Spring Boot)

### 1. Start MySQL 8.4, Redis, and RabbitMQ
```bash
cp .env.example .env
docker compose up -d
```

### 2. Run Backend (Executes Flyway Migrations `V1`–`V8` Automatically)
```bash
cd claimflow-backend
./mvnw spring-boot:run
```
*(On Windows PowerShell/CMD: `.\mvnw.cmd spring-boot:run`)*

### 3. Run Automated Verification Tests
```bash
cd claimflow-backend
.\mvnw.cmd test
```
This runs `ClaimflowBackendApplicationTests` against a fresh Testcontainers `mysql:8.4` instance and verifies:
- `flyway_schema_history` shows `success = 1` for all migrations (`V1`–`V8`)
- Every business table in the schema has a non-null `company_id` column
- Cross-company record requests return `404 Not Found`
- `PlanCsvLoaderService` normalizes dates, currency, categories, extended-warranty start dates, and idempotency

### 4. Import `SAS_PLANS_19NOV.csv` (Keep CSV Local Only — Do Not Commit PII)
Once the backend is running (`http://localhost:8080`):
```bash
curl -u user:<generated-password> \
  -H "X-Company-Id: 11111111-1111-1111-1111-111111111111" \
  -F "file=@/path/to/SAS_PLANS_19NOV.csv" \
  http://localhost:8080/api/plans/import
```
