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

Run the registration and numbering tests with mvn test from claimflow-backend.

