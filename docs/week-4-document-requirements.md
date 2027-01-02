# Week 4 document requirements

## Confirmed requirements

Source: Suvidha Assure BRD v1.0, §7.5, R15–R17 (p. 7).

| Item | Requirement |
|---|---|
| Attachments | Photos, bills and PDFs attached to a claim |
| Size limit | 8 MB per file |
| File type | The system must check the actual file type, beyond the filename |
| Required documents | Depend on claim type |
| Stage rule | A claim cannot move past approved until all required documents are present |
| Photographs | Serial number plate and fault are named in R16 |

## Proposed extensions

JPEG (.jpg, .jpeg), PNG (.png) and PDF (.pdf) are provisional choices. The client confirmed photos, bills and PDFs with an 8 MB per-file limit. Harpreet's exact extension list is pending. The exact byte definition of MB was not recorded.

## Required documents by claim type

| Claim type | Proposed required documents |
|---|---|
| EW | Purchase invoice/bill, serial number plate photo, fault photo |
| EW2 | Purchase invoice/bill, serial number plate photo, fault photo |
| EW3 | Purchase invoice/bill, serial number plate photo, fault photo |
| ADLD | Purchase invoice/bill, serial number plate photo, photo showing accidental or liquid damage |
| COMBO | Purchase invoice/bill, serial number plate photo, relevant fault or damage photo for the reported incident |

The BRD names the photographs in R16 without assigning mandatory documents to individual claim types. The client said the five-type checklist would be sent to Harpreet for review. All rows remain provisional. The proposed COMBO rule uses the relevant incident photo.

## Acceptance examples

- An allowed file under the size limit is accepted and associated with the claim.
- A wrong-type or oversized file is refused with a clear error.
- A claim at approved cannot advance while any required document is missing.
- A claim with all required documents can advance subject to the other stage rules.

## Printed documents

SAS_document_formats.pdf contains the service job sheet (p. 1) and replacement voucher advice (p. 2). These are printed outputs under BRD §9, not an upload-format allowlist.

## Implementation status

ClaimDocumentChecklist provides the business rule for identifying missing document kinds from a supplied checklist. Its rules are supplied by claim type. Unconfirmed types raise a pending-confirmation error. The proposed rows above are not enabled as production rules.

The isolated checklist test passes. Claim-stage integration and the upload workflow remain outstanding. Populate the rules after receiving the client's confirmed checklist.

## Approved-stage rule

ApprovedClaimDocumentGate checks the configured checklist before a claim leaves Approved. Tests cover complete and incomplete example checklists for all five claim types and the pending-confirmation case. No existing stage-transition handler was found in the current backend, so the gate is not yet connected to a persisted transition. Connect it when that handler is introduced. The example rules are test fixtures only.

## Stage workflow draft

ClaimStageWorkflow checks the normal stage sequence and calls the document gate when leaving either approved branch. Tests cover skipped stages, missing documents, pending checklists and the repair and replacement paths. This is an in-memory business rule and has not been connected to a database transition.

The draft treats rejected as terminal. The BRD permits reopening a same-fault claim within 30 days of closure, with a reason. Reopening and the exact rejected-claim closure path still need a workflow decision.

## Persisted stage changes

ClaimStageService now records the claim status and stage history in one transaction. It checks the document records when leaving an approved stage. V14 adds the document-record table. These records need to be supplied by the future document workflow.

ClaimWorkflowConfiguration reads claim-type requirements from `claim.documents.required`. No production checklist is enabled while client confirmation is pending. The service expects the plan type to be one of EW, EW2, EW3, ADLD or COMBO when checking approved-stage documents.

The targeted H2 tests passed for stage changes, history, missing documents and complete documents. MySQL migration verification and an API for invoking the service remain outstanding.

## Verification
The full offline Maven test suite passed using H2. MySQL migration verification could not run because this session was denied access to the Docker engine. No local MySQL executable was available on the command path.

## MySQL follow-up
The user-provided MySQL run successfully applied V14 and passed the numbering integration test. The integration test now also exercises stage history and document requirements using example rules. The updated test compiled and the H2 suite passed. Running the updated MySQL test remains pending because this session cannot access the Docker engine.

## Document business records
ClaimDocumentRecordService associates a document kind and an existing document reference with a claim. The stage service reads these records for its checklist. This service does not transfer or inspect files. The targeted H2 tests passed.

The user-provided MySQL run passed the migration and stage-history checks before this record service was added. The new service has been tested on H2.

## Configuration verification
The Spring configuration binding test now covers all five claim types using example rules. The full H2 Maven test suite passed. No example rules are enabled in production.

Outstanding acceptance items remain the client's confirmed checklist and extensions, the application-facing workflow, and actual file-upload verification.

## Claims screen
The claims list now displays the recorded document count and checklist status from the backend. It shows missing document kinds for configured rules and a pending-confirmation message for unconfigured claim types. The screen is read-only. Stage changes and file uploads are not available from this screen.

The frontend production build and full H2 Maven test suite passed. The new claims-list query has not yet been verified in the MySQL integration run or in a live browser session.
