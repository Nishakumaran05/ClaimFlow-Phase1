# Cooling-off change

The policy applies to breakdown registrations on or after `cooling-off.effective-date` for extended warranty plans sold after the appliance invoice date. The default is `2027-01-01`; confirm the release year before deployment. The sale date is day one, so the first eligible date is sale date plus 30 calendar days. Other claim types and plans sold on or before the invoice date continue through the existing checks. Missing, invalid or future sale dates are held.

## Integration

POST to `/api/claims` as an authenticated user with branchId, planId, faultDate, claimType (BREAKDOWN, DAMAGE or OTHER), faultType and faultDescription. The service checks branch membership. Inspect the returned decision. REFUSE is recorded as REJECTED, HOLD as HELD_FOR_REVIEW, and PASS as REGISTERED. The policy recognises stored EW, EW2, EW3 and EW 3YR plan codes. Combined plans remain under their existing checks.

The separate UTF-8 CSV has the headers `PLAN_NO,INVOICE_DT,PLAN_SALE_DATE`. Dates use `YYYY-MM-DD`; blank sale dates remain unknown. Import with the opt-in application properties `cooling-off.sale-file` and `cooling-off.company-id`. The importer matches the plan and invoice within that company. Invalid sale dates are set to unknown and reported for review. Remove the import properties after the import.

`CoolingOffReviewService.listForReview` lists registrations for a company and a date range. Unclassified historical claims are included for manual classification. Authorised staff can recheck a held claim with `resolveHeld` after correcting its sale date. The service records the outcome. Staff can append interim decisions with `recordDecision`. The service does not send lists or change previously registered claim stages. Arrange the agreed morning delivery and manual decisions through the existing authorised operations process. These internal methods must only be exposed to authorised staff.

## Release checks

The V5 correction renames the reserved SQL identifier row_number to csv_row_number, matching the inspected local database. V13 now indexes the existing claim and plan keys. These migrations may have been applied in other environments. Check their history and schema before any Flyway repair. In the inspected local database, V5 already has csv_row_number and V13 failed before changing the schema. The MySQL test is opt-in with `-Dtest=CoolingOffMySqlTest -Dcooling.mysql=true` and uses an isolated container. The H2 tests use a simplified schema.
