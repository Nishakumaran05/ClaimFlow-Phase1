# ClaimFlow Database Schema & SAS CSV Load Guide

## Flyway Migrations (`claimflow-backend/src/main/resources/db/migration`)

| Migration | Tables Created / Seeded | `company_id` Present |
| --- | --- | --- |
| `V1__organisation.sql` | `organisation` | Yes (`CHAR(36) NOT NULL UNIQUE`) |
| `V2__branch.sql` | `branch` | Yes (`CHAR(36) NOT NULL`, FK to `organisation`) |
| `V3__role.sql` | `role` | Yes (`CHAR(36) NOT NULL`, FK to `organisation`) |
| `V4__users.sql` | `users`, `user_branch` | Yes (`CHAR(36) NOT NULL` on both) |
| `V5__plan_and_partner_tables.sql` | `service_partner`, `service_partner_coverage`, `labour_rate_card`, `tv_brand_warranty_rule`, `plan_import_batch`, `plan`, `plan_import_row_report` | Yes (`CHAR(36) NOT NULL` on all 7 tables) |
| `V6__claim.sql` | `claim_number_sequence`, `claim`, `claim_document`, `claim_estimate_line` | Yes (`CHAR(36) NOT NULL` on all 4 tables) |
| `V7__claim_stage_history.sql` | `claim_stage_history` | Yes (`CHAR(36) NOT NULL`) |
| `V8__seed_suvidha_assure.sql` | Seeds Suvidha Assure (`11111111-1111-1111-1111-111111111111`), 3 branches (`NOIDA_HQ`, `DELHI_NCR`, `LUCKNOW`), 6 roles | Yes |

## How `SAS_PLANS_19NOV.csv` Anomalies Are Handled (`PlanCsvLoaderService`)

1. **Dates (`INVOICE_DT`, `PLAN_START`, `PLAN_END`)**: Parses `yyyy-MM-dd`, `dd-MM-yyyy`, `dd/MM/yyyy`, `dd/MM/yy`, and `dd-MMM-yyyy`.
2. **Invoice Value (`INVOICE_VAL`)**: Strips `Rs.`, `INR`, and commas; converts rupees to whole paise (`BIGINT`). Blank or zero values are flagged in `plan_import_row_report`.
3. **Category Aliases (`CATEGORY`)**: Normalizes `REF`/`FRIDGE`/`Refrigerator` -> `REFRIGERATOR`, `WM`/`W/M`/`Washing Machine` -> `WASHING_MACHINE`, `AC`/`SPLIT AC`/`Air Conditioner` -> `AIR_CONDITIONER`, `TV`/`LED TV`/`Television` -> `TELEVISION`, `MOBILE`/`Mobile Phone`/`Phone` -> `MOBILE`.
4. **Plan Types (`PLAN_TYPE`)**: Normalizes `Extended Warranty 1 Yr` -> `EW`, `Extended Warranty 2 Yr` -> `EW2`, `Extended Warranty 3 Yr` -> `EW3`, `EW+ADLD` -> `COMBO`.
5. **Extended Warranty Start Date Risk (BRD R7 & Section 8)**: For `EW`/`EW2`/`EW3`, `coverage_start_date` is computed as `invoice_date + manufacturer_warranty_months` (12 months default, or brand-specific rule from `tv_brand_warranty_rule`), correcting rows where the sales export mistakenly put `INVOICE_DT` into `PLAN_START`.
6. **Duplicate `PLAN_NO` & Idempotency (BRD R29)**: Re-importing the exact same file (matching SHA-256) returns the existing batch without changes. Duplicate `PLAN_NO` rows inside a file are logged as `SKIPPED` in `plan_import_row_report`.

## Verification SQL Checks (Run on MySQL 8.4)

```sql
-- 1. Verify all Flyway migrations succeeded
SELECT installed_rank, version, description, script, success
FROM flyway_schema_history
ORDER BY installed_rank;

-- 2. Verify every business table has a NOT NULL company_id column
SELECT table_name, column_name, data_type, is_nullable
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND column_name = 'company_id'
ORDER BY table_name;
```
