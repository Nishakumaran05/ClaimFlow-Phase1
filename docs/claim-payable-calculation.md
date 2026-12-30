# Claim payable calculation

Source: Suvidha Assure BRD v1.0, R21–R26, section 11 rules 3, 4, 7 and 9, and Annexure A.3.

## Rules in plain words

1. Use the plan invoice value and the age on the date of fault. Up to the 12-month invoice anniversary use 100% of invoice value, up to 24 months use 80%, up to 36 months use 65%, up to 48 months use 50%, and after that use 40%.
2. Add the parts and labour lines (quantity times unit rate). If the estimate is strictly greater than 70% of the depreciated value, repair is unavailable and the replacement voucher is the depreciated value minus the amount already paid on the plan, with a minimum of zero. Otherwise the claim is a repair. The threshold uses the full estimate before any cap.
3. For repair, allocate each line in line-number order, up to the invoice value still available after previous payments and earlier lines. A replacement has zero payable on its repair lines and a separate voucher. Total paid must never exceed the invoice value.
4. Compare labour unit rates with the applicable category rate card. Above-card labour needs a technical officer. Claims above Rs. 8,000 and all replacements also need technical approval. A missing rate card requires review. The calculation is a recommendation and does not authorize or record a payment.

## Rounding rule

Keep monetary inputs in paise and calculate percentages exactly using decimal arithmetic. Do not round depreciation or the 70% threshold before comparing. At the end, round the payable to the nearest whole rupee, with half a rupee rounded up (HALF_UP). For repair, round the cumulative capped amount at each line boundary and subtract the previously rounded cumulative amount. This makes the line amounts add up to the rounded total. Limit the rounded total to the whole rupees available under the invoice cap. Round the replacement voucher once using the same rule.

## Review cases — hand calculations

All amounts below are in rupees. Assume the stated labour rates have a matching rate card unless noted.

### 1. Ordinary repair

Invoice 20,000, fault at 18 months, already paid 0. Depreciation is 20,000 × 80% = 16,000. The threshold is 16,000 × 70% = 11,200. Lines are parts 6,000, labour 1,200 and labour 800. The estimate is 8,000, below the threshold. The remaining invoice balance is 20,000. Pay 6,000, 1,200 and 800, totalling **8,000**.

### 2. Replacement

Invoice 15,001, fault at 30 months, already paid 2,000. Depreciation is 15,001 × 65% = 9,750.65. The threshold is 9,750.65 × 70% = 6,825.455. Parts 6,000 plus labour 1,000 gives 7,000, above the threshold. Repair lines pay 0. The voucher is 9,750.65 − 2,000 = 7,750.65, rounded to **7,751**.

### 3. Repair limited by previous payments

Invoice 10,000, fault at 42 months, already paid 7,800. Depreciation is 10,000 × 50% = 5,000. The threshold is 5,000 × 70% = 3,500. Parts 1,800.50 plus labour 1,199.50 gives 3,000, so repair is allowed. Only 10,000 − 7,800 = 2,200 remains. The first line rounds to 1,801. The cumulative capped amount is 2,200, so the second line pays 2,200 − 1,801 = 399. Total payable is **2,200**.

## Implementation decisions to confirm

The BRD specifies whole rupees at the end but does not specify ties or allocation of fractional rupees. This design uses HALF_UP and cumulative rounding. Anniversary dates are inclusive in each age band. Rate cards are selected for the fault date and the latest active effective date. Above-card amounts are flagged for technical review without silently reducing the estimate. These choices should be confirmed with the client.

The stored total paid is assumed to include historical payments. The service rejects a total below the historical amount. Service partners may only view claims assigned to their partner record.

## Server verification

`GET /api/claims/{id}/payable` calculates from the stored plan and estimate lines for the authenticated company and branch. It returns the decision, each line's suggested payable, the total and any replacement voucher. It does not record approval or pay the claim. Run `mvnw.cmd test` from the backend directory for the review cases and boundary tests.
