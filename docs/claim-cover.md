# Claim registration cover

BRD R8 (§7.3) requires refusing registration unless the plan was in force on the date of fault.

Under §11, extended warranty starts when the manufacturer warranty ends. The manufacturer period is 12 months from invoice, or 24 months for listed television brands. Damage protection lasts one year from invoice.

## Date conventions

The implementation treats the invoice anniversary after the manufacturer period as the first covered day for extended warranty. The stored plan end is the last covered day. Damage protection ends the day before the first invoice anniversary, or earlier if the stored plan end is earlier. Combined plans use the invoice date through the stored plan end for this date check.

The BRD does not supply the television brand list. For television extended warranties, populate `manufacturer_warranty_months` with the confirmed value of 12 or 24. Registration refuses these plans until that value is supplied. Other categories default to 12 months.

The coverage check runs before number allocation. Accepted claims retain the plan ID and fault date. Existing claims remain valid with these fields empty. Plan type values are `EXTENDED_WARRANTY`, `DAMAGE_PROTECTION`, and `COMBINED`, with spaces and hyphens also accepted.

## Verification

Run `mvn test` from `claimflow-backend`. The registration tests cover active and inactive dates, no number consumption on refusal, and existing numbering behavior.
