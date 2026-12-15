Ticket state: NOT_STARTED

# LOAN_APP-6: Loan quote and schedule

Type: feature, backend ticket. It is feature 3 of `specs/ROADMAP.md` (step 2 of the suggested order).

## What it does
A user asks how a purchase would be paid with a payment plan, and is told the exact schedule: when each installment is
due, how much of it pays the purchase and how much is interest, and how much is paid in total. It is the core money
calculation of the service: checkout, loans, payments, early payoff and refunds all use the same schedule.

Asking for a quote changes nothing and is open to anyone: the user does not need to be an operator or to be identified.

## Inputs
1. **Purchase amount**: in dollars and cents. Required. It has to be greater than $0.00.
2. **Payment plan**: the code of one of the plans, like `PAY_IN_4`. Required. The plan defines how many installments
   there are, how often they are due, the interest rate, and the smallest and largest purchase it accepts.
3. **Start date**: the day the purchase is made. Optional: if it is not given, it is today. It cannot be before today.

## Output
A schedule with:

| Part | Meaning |
|------|---------|
| Purchase amount, plan and start date | What was asked, with the start date that was used. |
| Installments, in order | For each: its number (from 1), the day it is due, the part of it that pays the purchase, the part that is interest, and the total of both. |
| Total interest | The sum of the interest of all the installments. |
| Total to pay | The sum of the totals of all the installments: what the customer pays. |
| Notices | Sentences that tell the user something about the schedule that they could not guess. Today there is one: when the first installment of a monthly plan is moved to the next month (rule 5), a sentence says so and why. There are none otherwise. |

The plan's frequency and interest rate are part of the answer too, so the user can show them.

## State
* The quote reads the plan as it is now: its terms, and whether it is still offered or has been retired.
* It remembers nothing and changes nothing: asking again gives the same schedule (apart from today's date, when no
  start date is given).

## Rules

### Due dates
4. A plan with installments **every 2 weeks**: the first installment is due at the end of the first period, 14 days after
   the start date, and each next one 14 days after the previous. Nothing is due on the start date itself.
5. A plan with **monthly** installments: the first installment is due on the last day of the start date's month, and each
   next one on the last day of the following month (February's last day is the real one, 28 or 29). If fewer than 15
   days are left in the start date's month, counting from the start date to the last day of the month, the first one is
   due on the last day of the next month instead, so a customer always has time before the first payment. The user is
   told so in a notice: "Your first payment is due on April 30, 2026 and not on March 31, 2026, because it is a policy of
   the company not to charge the first installment in the current month if there are less than 15 days left in the
   month." (with the dates of that quote).

### Money
6. All the money is in whole cents. Every rounding is half up.
7. The **interest rate of a period** is the plan's annual interest rate divided by 26 for installments every 2 weeks, and
   by 12 for monthly ones. Every period counts the same, whatever the number of days between the dates.
8. The **installment amount** is the same for every installment but the last:
   * Plan with no interest: the purchase divided by the number of installments, rounded.
   * Plan with interest (equal payments): `amount × r / (1 − (1 + r) ^ −n)`, rounded, where `r` is the interest rate of a
     period and `n` the number of installments.

   The calculation uses exact decimal numbers with 34 significant digits. Only the results are rounded.
9. **Each installment, in order:** its interest is the principal that is still unpaid times the interest rate of a period,
   rounded. The part that pays the purchase is the installment amount minus that interest, and for the last installment
   it is whatever remains unpaid. Its total is the two added.

   So the parts that pay the purchase always add up to the purchase exactly, and the last installment's total can differ
   from the others by a few cents, more or less, because of the roundings.
10. No installment can pay $0.00 or less of the purchase (for example, $0.06 split in 4). Such a quote is refused.
11. The same inputs always give the same schedule.
12. The interest rate is a nominal annual rate split into equal periods, as above. It is not a regulated APR, which
    also takes into account compounding and the dates.

### Who can ask
13. Anyone. A quote shows nothing that the list of plans does not already show.

## What the user is told when it cannot be done
Nothing is calculated in these cases. The problems come in this order, and the user is told about all those of the first
group that has any, at once:

1. What was typed cannot be read: something is missing, an amount is not a number, a start date is not a date.
2. The values break a rule: the amount is not greater than $0.00, the start date is before today.
3. The plan: it does not exist, it is retired, the amount is outside its limits, or the purchase is too small to split.

So the problems of the second group are told once those of the first have been fixed, and the plan is only looked at when
the inputs are fine.

| When | The user is told |
|------|------------------|
| The purchase amount is missing | Enter the purchase amount. |
| The purchase amount is not a number | The purchase amount must be a number. |
| The purchase amount is not greater than $0.00 | The purchase amount must be greater than $0.00. |
| The plan is missing | Enter the payment plan. |
| The start date is not a date | Choose a valid start date. |
| The start date is before today | The start date cannot be in the past. |
| No plan has that code | We could not find that payment plan. |
| The plan is retired | This plan is not offered any more. |
| The amount is outside the plan's smallest and largest purchase (the limits themselves are accepted) | This plan accepts purchases from $50.00 to $1,000.00. (with that plan's limits) |
| An installment would pay $0.00 or less of the purchase (rule 10) | The purchase is too small to split with this plan. |

## Out of scope
* Keeping the quote, or turning it into a loan (checkout and loans, later features).
* A regulated APR, fees of any kind, variable rates, down payments other than the first installment, other currencies.
* Early payoff and refunds, which recalculate a schedule (their own features).
* The screen that shows the quote (the webapp project).

## Examples
In these examples today is December 15, 2026 unless a start date is given. The plans are the ones of the roadmap:

| Plan | Code | Installments | How often | Interest a year | Purchases accepted |
|------|------|--------------|-----------|-----------------|--------------------|
| Pay in 4 | `PAY_IN_4` | 4 | Every 2 weeks | 0% | $50.00 to $1,000.00 |
| 3 months | `MONTHS_3` | 3 | Monthly | 0% | $100.00 to $2,000.00 |
| 6 months | `MONTHS_6` | 6 | Monthly | 15% | $200.00 to $5,000.00 |
| 12 months | `MONTHS_12` | 12 | Monthly | 30% | $500.00 to $10,000.00 |

### 1. Pay in 4, no interest
A $100.00 purchase with `PAY_IN_4`:

| # | Due | Pays the purchase | Interest | Total |
|---|-----|-------------------|----------|-------|
| 1 | 2026-12-29 | $25.00 | $0.00 | $25.00 |
| 2 | 2027-01-12 | $25.00 | $0.00 | $25.00 |
| 3 | 2027-01-26 | $25.00 | $0.00 | $25.00 |
| 4 | 2027-02-09 | $25.00 | $0.00 | $25.00 |

* Total interest: $0.00.
* Total to pay: $100.00.
* Nothing is due on December 15, the start date: the first installment is 14 days later.

A purchase of $100.01 with the same plan:

* Installments 1 to 3: $25.00 each.
* Installment 4: $25.01, because the last installment takes the cent.


### 2. Three months, no interest, and the 15-day rule
A $300.00 purchase with `MONTHS_3`, each installment $100.00:

| Start date | Days left in the month | Installment 1 | Installment 2 | Installment 3 |
|------------|------------------------|---------------|---------------|---------------|
| 2026-03-10 | 21 | 2026-03-31 | 2026-04-30 | 2026-05-31 |
| 2026-03-16 | 15 | 2026-03-31 | 2026-04-30 | 2026-05-31 |
| 2026-03-17 | 14 | 2026-04-30 | 2026-05-31 | 2026-06-30 |
| 2026-03-20 | 11 | 2026-04-30 | 2026-05-31 | 2026-06-30 |

The notice of the rule, in the quotes where it applies:

* Start dates 2026-03-17 and 2026-03-20: "Your first payment is due on April 30, 2026 and not on March 31, 2026,
  because it is a policy of the company not to charge the first installment in the current month if there are less
  than 15 days left in the month."
* Start dates 2026-03-10 and 2026-03-16: no notice, the first installment is due at the end of March.

### 3. Six months at 15%
A $600.00 purchase with `MONTHS_6`, starting 2026-03-10:

* Interest rate of a period: 1.25%.
* Installment amount: $104.42.

| # | Due | Pays the purchase | Interest | Total |
|---|-----|-------------------|----------|-------|
| 1 | 2026-03-31 | $96.92 | $7.50 | $104.42 |
| 2 | 2026-04-30 | $98.13 | $6.29 | $104.42 |
| 3 | 2026-05-31 | $99.36 | $5.06 | $104.42 |
| 4 | 2026-06-30 | $100.60 | $3.82 | $104.42 |
| 5 | 2026-07-31 | $101.86 | $2.56 | $104.42 |
| 6 | 2026-08-31 | $103.13 | $1.29 | $104.42 |

* Total interest: $26.52.
* Total to pay: $626.52.
* The parts that pay the purchase add up to $600.00.

### 4. Twelve months at 30%: the last installment differs
A $1,000.00 purchase with `MONTHS_12`, today:

* Interest rate of a period: 2.5%.
* Installment amount: $97.49.
* December 15 has 16 days left in the month, so the first installment is due on the last day of December.

| # | Due | Pays the purchase | Interest | Total |
|---|-----|-------------------|----------|-------|
| 1 | 2026-12-31 | $72.49 | $25.00 | $97.49 |
| 2 | 2027-01-31 | $74.30 | $23.19 | $97.49 |
| 3 | 2027-02-28 | $76.16 | $21.33 | $97.49 |
| 4 | 2027-03-31 | $78.06 | $19.43 | $97.49 |
| 5 | 2027-04-30 | $80.02 | $17.47 | $97.49 |
| 6 | 2027-05-31 | $82.02 | $15.47 | $97.49 |
| 7 | 2027-06-30 | $84.07 | $13.42 | $97.49 |
| 8 | 2027-07-31 | $86.17 | $11.32 | $97.49 |
| 9 | 2027-08-31 | $88.32 | $9.17 | $97.49 |
| 10 | 2027-09-30 | $90.53 | $6.96 | $97.49 |
| 11 | 2027-10-31 | $92.79 | $4.70 | $97.49 |
| 12 | 2027-11-30 | $95.07 | $2.38 | $97.45 |

* Total interest: $169.84.
* Total to pay: $1,169.84.
* The parts that pay the purchase add up to $1,000.00.
* The last total is 4 cents less than the others.

### 5. What the user is told
| The user asks for | The user is told |
|-------------------|------------------|
| $49.99 with `PAY_IN_4` | This plan accepts purchases from $50.00 to $1,000.00. |
| $1,000.01 with `PAY_IN_4` | This plan accepts purchases from $50.00 to $1,000.00. |
| $50.00 or $1,000.00 with `PAY_IN_4` | The schedule (the limits are accepted). |
| $100.00 with a plan code that does not exist | We could not find that payment plan. |
| $100.00 with a retired plan | This plan is not offered any more. |
| $0.06 with a plan whose smallest purchase is $0.01, split in 4 (the last would pay $0.00) | The purchase is too small to split with this plan. |
| $0.00 with `PAY_IN_4` | The purchase amount must be greater than $0.00. |
| "abc" as the amount | The purchase amount must be a number. |
| $100.00, and no plan | Enter the payment plan. |
| $0.00 and no plan | Enter the payment plan. (Once the plan is entered: The purchase amount must be greater than $0.00.) |
| An amount that is not a number, and a start date that is not a date | Both sentences, at once. |
| $100.00 with `PAY_IN_4`, start date December 14, 2026 | The start date cannot be in the past. |
| $100.00 with `PAY_IN_4`, start date "15-12-2026" | Choose a valid start date. |
