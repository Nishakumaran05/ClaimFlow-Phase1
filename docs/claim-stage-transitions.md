# Claim stage transitions

Source: Suvidha Assure BRD v1.0, R11–R14 and section 11, rules 6 and 10.

## Stages in order

1. Registered
2. Partner assigned
3. Diagnosed
4. Estimate submitted
5. Approved for repair, approved for replacement, or rejected
6. Repaired or voucher issued, depending on the decision
7. Customer confirmed
8. Closed

Cancelled is an exception for a claim registered by mistake. Reopening is an
exception for the same fault within 30 days of closure, with a reason.

## Allowed moves

| From | To |
|---|---|
| REGISTERED | PARTNER_ASSIGNED |
| PARTNER_ASSIGNED | DIAGNOSED |
| DIAGNOSED | ESTIMATE_SUBMITTED |
| ESTIMATE_SUBMITTED | APPROVED_FOR_REPAIR |
| ESTIMATE_SUBMITTED | APPROVED_FOR_REPLACEMENT |
| ESTIMATE_SUBMITTED | REJECTED |
| APPROVED_FOR_REPAIR | REPAIRED |
| APPROVED_FOR_REPLACEMENT | VOUCHER_ISSUED |
| REPAIRED | CUSTOMER_CONFIRMED |
| VOUCHER_ISSUED | CUSTOMER_CONFIRMED |
| CUSTOMER_CONFIRMED | CLOSED |
| REGISTERED | CANCELLED, with reason |
| CLOSED | REGISTERED, with reason and same-fault confirmation within 30 days |

## Decisions to confirm

The BRD does not specify how a rejected claim is closed. This implementation
leaves REJECTED terminal pending client confirmation. It allows cancellation
from REGISTERED only. Reopening restarts at REGISTERED on the same claim.
The actor confirms the same fault in the request. Independent fault verification
and role-specific approval rules remain separate business controls.

## Server behavior

POST /api/claims/{id}/stage accepts a JSON body such as
`{"stage":"PARTNER_ASSIGNED"}`. A disallowed move returns HTTP 409.
The server obtains the actor from the authenticated session and checks company
and branch membership. It locks the claim and writes the update and history
entry in one transaction. History records the actor, branch and database time.
Unknown claims or claims outside the actor's branch return HTTP 404.
