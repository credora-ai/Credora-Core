# Seeded investigation scenarios

All identities and contact details are fictional. Re-run the reset seed to refresh dates relative to today in UTC. Amounts use the single simulated currency.

| User ID | Username | National ID | Mobile | Facilities | Applications | Payment examples | Expected financial situation |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | customer01 | SIM-0001 | +12025550101 | 1, 41 | 1, 41, 61 | 1011 successful, 1021 partial success, 1022 failed, 1033 pending | Facility 1 spent all 1,000 at merchants 1 and 2, owes 850 including 150 overdue. Facility 41 has 750 available and owes 850 with no overdue debt. Cash wallet holds 1,000. Installment 104 is next and requires 100. |
| 2 | customer02 | SIM-0002 | +12025550102 | 2, 42 | 2, 42, 62 | 2011 successful, 2022 failed | Both facilities are closed and fully repaid. Each still records 750 unused credit. There are no overdue or upcoming unpaid installments. |
| 3 | customer03 | SIM-0003 | +12025550103 | 3, 43 | 3, 43 | 3011 successful, 3021 partial success | Both facilities retain all 1,000 of their allocations and have no purchases. Each still owes 850, including 150 overdue. |
| 4 | customer04 | SIM-0004 | +12025550104 | 4, 44 | 4, 44, 64 | 4011 successful, 4022 failed | Each facility has 750 available and 850 outstanding. The 250 cash wallet can cover one upcoming installment, while aggregate overdue debt is 300. |
| 5 | customer05 | SIM-0005 | +12025550105 | 5, 45 | 5, 45, 65 | 5011 successful, 5022 failed | Future-dated schedules give zero overdue debt. The earliest remaining installment is 502, with 50 due. Wallet balance is zero. Its deposits are failed or pending. |
| 6 | customer06 | SIM-0006 | +12025550106 | 6, 46 | 6, 46, 66 | 6011 successful, 6033 pending | Suspended account with credit, purchase and installment history available for investigation. |
| 21 | customer21 | SIM-0021 | +12025550121 | 21 | 21, 81 | 21011 successful, 21021 partial success | Its 1,050 wallet can cover all 850 of outstanding debt. |
| 49 | customer49 | SIM-0049 | +12025550149 | — | 63 | — | Application 63 is pending. The customer has no credit facilities, installments, payments or purchases. |
| 50 | customer50 | SIM-0050 | +12025550150 | — | — | — | No credit history and no wallet transactions. Cash wallet exists with zero balance. Collection pages are empty and next installment returns 204. |

Merchants 1 and 2 have completed purchases from facility 1. Merchants 19 and 20 are inactive and have no purchases. Financier 1, Silver Elm Finance, funded facility 1. Financier 5, Old Mill Funding, is inactive and appears in application history.

## Questions for a future operations assistant

- Find the customer with national ID SIM-0001. Which facility ran out of purchase credit, and which merchants account for the spending?
- What are the outstanding and overdue amounts for customer01 across both facilities?
- Why did payment 1022 fail? Did that attempt reduce installment 102’s balance?
- Can the current cash wallet for customer05 cover the next installment?
- Why does customer03 owe money when neither facility has any purchases?
- Does customer02 have any remaining debt or upcoming installments?
- Is customer49’s application approved? Why does their credit facility list come back empty?
- Who funded facility 1, and is the financier active?
- Does the customer with mobile +12025550150 have any wallet activity or credit history?
