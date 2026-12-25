# Claim numbering

New numbers use `ORGANISATION-BRANCH-YYYY-NNNNNN`, for example
`12-CHN-2026-000001`. ORGANISATION is the numeric organisation ID, BRANCH is the
branch's uppercase alphanumeric code, and YYYY is the UTC registration year.
The ordinal starts at 1 for each branch and year. Six digits is a minimum
width. Branch codes must remain stable once claims have been issued.

## Decision

Use a locked counter keyed by branch ID and year. Branch codes are unique only
within an organisation, so the organisation ID is included in the displayed number.
An upsert creates the counter on first use, then a row lock serializes
increments. The counter update and claim insert share one transaction.
A failed insert rolls back the increment, leaving no gap. Database sequences
can consume values on rollback and would need additional partitioning.

The existing unique constraint on claim.claim_number remains in force.
Do not reset counters or delete issued claims if historical continuity is
required. Existing claim numbers are unchanged. Before enabling registration
on a database with existing numbers in this format, reconcile those numbers
and seed the corresponding counters to the highest issued ordinal.

## MySQL validation

Install and start Docker Desktop with Linux containers enabled. From
`claimflow-backend`, run

```powershell
mvn -Pmysql-validation verify
```

The integration test starts a disposable MySQL 8.4 container, applies the
Flyway migrations, and checks 20 parallel registrations for consecutive,
unique numbers. The container is removed after the test. The normal
`mvn test` command continues to use H2.

A successful run ends with `BUILD SUCCESS` and the
`ClaimNumberMySqlIT` report under `target/failsafe-reports`.
If Docker is unavailable, the integration test fails so that missing MySQL
validation cannot be mistaken for a pass. Docker must be able to pull
`mysql:8.4` on the first run.
