# ClaimFlow Decision Log

This log records architectural and data-handling decisions made during ClaimFlow Release 1.0 implementation (BRD Annexure A.5).

## DL-001: Database Engine Alignment (MySQL 8.4 + Flyway)
- **Context**: The team's Phase-1 repository (`Nishakumaran05/ClaimFlow-Phase1`) initialized `docker-compose.yml` and `pom.xml` with MySQL 8.4 (`claimflow-mysql-uq`, port `3355`), while BRD Annexure A.1 specifies PostgreSQL + Flyway. Per user direction, MySQL 8.4 is used with Flyway (`flyway-core` + `flyway-mysql`).
- **Decision**: Use MySQL 8.4 (`InnoDB`, `utf8mb4_unicode_ci`) with strict Flyway migrations (`V1`–`V8`) and `spring.jpa.hibernate.ddl-auto=validate` so Hibernate validates entities against the migrated schema without modifying tables.

## DL-002: Multi-Company Tenant Isolation (`company_id` on Every Business Table)
- **Context**: Week-2 schema task and BRD Annexure A.2 require `company_id` on every business table, including `organisation` (`V1__organisation.sql`), and returning "not found" (`404`) when accessing another company's records.
- **Decision**: Every table carries `company_id CHAR(36) NOT NULL` referencing `organisation(company_id)`. Child tables enforce composite foreign keys `(company_id, <fk_id>)` where supported so cross-tenant references are impossible at the database level.

## DL-003: Monetary Values Stored in Whole Paise
- **Context**: BRD Annexure A.3 prohibits floating-point money storage/calculations.
- **Decision**: All monetary columns (`invoice_value_paise`, `approval_limit_paise`, `max_rate_paise`, `depreciated_value_paise`, `estimate_total_paise`, `approved_amount_paise`, `voucher_amount_paise`, `total_paid_paise`) are stored as `BIGINT` in whole paise.

## DL-004: Personal Data Protection (Annexure A.4)
- **Context**: `SAS_PLANS_19NOV.csv` contains real customer names, mobile numbers, and addresses.
- **Decision**: Real CSV files (`*.csv`) are excluded via `.gitignore`. All automated tests use synthetic non-PII data, and `PlanCsvLoaderService` never logs customer names, phone numbers, or serial numbers.
