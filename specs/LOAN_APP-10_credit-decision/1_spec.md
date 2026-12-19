Ticket state: NOT_STARTED

# LOAN_APP-10: Credit decision

Type: feature, backend ticket. It is feature 4 of `specs/ROADMAP.md`. It comes after the loans (LOAN_APP-9) and before
the loan state on a date (the simulation).

## What it does
It decides whether a user can take a loan for an amount, and says why not when they cannot. It does two things:

1. A user can ask: "could I borrow this amount?", and gets the decision. Nothing is saved and no loan is created.
2. Taking a loan (LOAN_APP-9) asks for the decision every time. If it is a decline, the loan is not created and the user
   is told every reason.

## Inputs
To ask for a decision (a signed-in user, for themself):

1. **User**: the number of the user who would borrow: the signed-in user. Required.
2. **Amount**: in dollars and cents. Required. Greater than $0.00.

Taking a loan has the inputs it already has (LOAN_APP-9). The decision uses its user and its amount.

## Output
| Asked for | The user gets |
|-----------|---------------|
| A decision | The user, the amount, the result (approved or declined) and the reasons: none when approved, one for each rule that failed when declined. |
| Taking a loan | If approved, the loan, as in LOAN_APP-9. If declined, the user is told every reason and no loan is created. |

A decline is an answer, not an error, when the user asks for a decision. It is a refusal when taking a loan.

## State
* The decision reads: the user's credit limit, and their loans with their installments (the status of each loan, and the
  due date, the total and the state of each installment).
* It remembers and changes nothing. A decision is worked out every time it is asked for, even for the same user and the
  same amount, and it is never reused.
* Each decision is written in the log: approved or declined, with its reasons.

## Rules
All of them must hold to approve. A decline tells every rule that failed, not only the first one.

| Reason | The rule |
|--------|----------|
| The amount exceeds the available credit | The amount is at most the user's credit limit minus what is still to be paid on their active loans: the total, interest included, of their installments that are not paid yet: those whose state is not paid, and those with no state (not paid yet, and not due). A paid installment does not count. |
| An installment is overdue | None of the user's installments is overdue: one whose due date is before today and whose state is not paid. An installment whose state is none is not overdue; one due today is not overdue yet. |
| Too many active loans | The user can have 3 active loans: if they have 3 already, the 4th is declined. |

* The number of active loans allowed (3) can be changed without a new release. The credit limit is the user's own
  (LOAN_APP-7).
* Today's loans have installments with no state, so no one is overdue until the simulation (the loan state on a date) sets
  the states. Meanwhile a new loan uses its whole total of the user's credit.
* Every loan is active for now (the other statuses are in `specs/TODO.md`).
* When taking a loan, the decision is the last check: it is made only once the user, the merchant, the plan and the amount
  have been accepted. A refused loan does not use up its request key.

## Who can do what
| What | Who |
|------|-----|
| Ask for a decision | A signed-in user, for themself. |
| Take a loan | As in LOAN_APP-9. |

## What the user is told when it cannot be done
For a decision, nothing is saved in any case (nothing is ever saved). The problems come in this order, as in LOAN_APP-9, and
all those of one step are told at once:

1. The user is not signed in.
2. What was typed cannot be read: the amount is missing or is not a number.
3. The user is not allowed to do it.
4. What was typed breaks a rule: the amount is not greater than $0.00.
5. The user is not registered.

| When | The user is told |
|------|------------------|
| The user is not signed in | We could not tell who you are. Please sign in again. |
| The user is not allowed | You do not have permission to do this. |
| The amount is missing | Enter the purchase amount. |
| The amount is not a number | The purchase amount must be a number. |
| The amount is not greater than $0.00 | The purchase amount must be greater than $0.00. |
| The user is not registered | We could not find that user. |

When taking a loan, a decline is step 8 of its problems, after the seven of LOAN_APP-9. The user is told that the loan was
not approved, followed by one sentence for each reason:

| The reason | The user is told |
|------------|------------------|
| The amount exceeds the available credit | The purchase amount is more than your available credit of $1,000.00. (with the credit available, as it is that day) |
| An installment is overdue | You have an installment that is overdue. |
| Too many active loans | You already have 3 active loans, the most allowed. (with the number allowed) |

The sentences in these tables are proposed: to be reviewed.

## Out of scope
* Storing decisions, a history of them, or reusing an approval.
* Credit bureau data, scoring, adverse action letters.
* Changing a user's credit limit.
* Letting an operator ask for another user's decision (`specs/TODO.md`).
* Setting the state of an installment (the simulation does it).

## Examples
In these examples today is December 18, 2026 (UTC). Users 20, 30, 40 and 50 are registered; user 99 is not. Users 20, 30 and
50 have the default credit limit ($1,500.00); user 40 has $300.00. Merchant 1 is "Book Store". The plans are PAY_IN_4 (4
installments every 14 days, no interest, purchases from $50.00 to $1,000.00) and MONTHS_3 (3 monthly installments, no
interest, the same limits). Unless an example says so, users have no loans.

### 1. Approved
| Who asks | Amount | Result | Reasons |
|----------|--------|--------|---------|
| User 20 | $100.00 | Approved | none |
| User 20 | $1,500.00 | Approved | none |
| User 40 | $300.00 | Approved | none |

Asking again gives the same answer, and nothing is saved.

### 2. The amount exceeds the credit
| Who asks | Amount | Result | Reasons |
|----------|--------|--------|---------|
| User 20 | $1,500.01 | Declined | The purchase amount is more than your available credit of $1,500.00. |
| User 40 | $300.01 | Declined | The purchase amount is more than your available credit of $300.00. |

### 3. Installments not paid use up the credit
User 30 has two active loans:
* Loan A, $600.00 with PAY_IN_4 ($150.00 each): the first two installments paid, the last two not paid.
* Loan B, $400.00 with PAY_IN_4 ($100.00 each): no installment has a state (not paid yet, not due).

What is still to be paid is $150.00 + $150.00 + $400.00 = $700.00 (the paid installments of loan A do not count). Their
available credit is $1,500.00 - $700.00 = $800.00.

| Who asks | Amount | Result | Reasons |
|----------|--------|--------|---------|
| User 30 | $800.00 | Approved | none |
| User 30 | $800.01 | Declined | The purchase amount is more than your available credit of $800.00. |

The interest counts: with a plan with interest, an installment not paid of $110.00 (of which $10.00 is interest) uses $110.00
of the credit.

### 4. Too many active loans
User 50 has three active loans of $100.00 each.

| Who asks | Amount | Result | Reasons |
|----------|--------|--------|---------|
| User 50 | $50.00 | Declined | You already have 3 active loans, the most allowed. |

With only two loans, user 50 would be approved.

### 5. An overdue installment
User 20 has one active loan with an installment of $25.00 that was due on December 1, 2026, with the state not paid.

| Who asks | Amount | Result | Reasons |
|----------|--------|--------|---------|
| User 20 | $50.00 | Declined | You have an installment that is overdue. |

| Installment due | State | Overdue? |
|-----------------|-------|----------|
| 2026-12-01 | not paid | Yes |
| 2026-12-17 | not paid | Yes |
| 2026-12-18 (today) | not paid | No |
| 2027-01-01 | not paid | No |
| 2026-12-01 | paid | No |
| 2026-12-01 | none | No |

### 6. Every reason is told
User 50 has three active loans of $500.00 each, with all their installments not paid, one of them due on December 1, 2026
(credit available: $1,500.00 - $1,500.00 = $0.00).

| Who asks | Amount | Result | Reasons |
|----------|--------|--------|---------|
| User 50 | $50.00 | Declined | The purchase amount is more than your available credit of $0.00. You have an installment that is overdue. You already have 3 active loans, the most allowed. |

### 7. Taking a loan
| Who | Asks for | Result |
|-----|----------|--------|
| User 20 | A loan of $100.00 with PAY_IN_4 at Book Store, key "k-1" | The loan is created, as in LOAN_APP-9. |
| User 40 | A loan of $300.01 with PAY_IN_4 at Book Store, key "k-2" | The loan is not approved: The purchase amount is more than your available credit of $300.00. Nothing is saved. |
| User 40 | A loan of $300.00 with PAY_IN_4 at Book Store, key "k-2" (the key of the refused loan) | The loan is created: the refused loan did not use up its key. |
| User 50 | Any loan, as in example 6 | The loan is not approved, with the three reasons of example 6. |

The decision is asked every time: two loans in a row each get their own decision. With the $1,000.00 PAY_IN_4 limit, user 20
can take a loan of $1,000.00 and then one of $500.00 (all their installments have no state, so they count), but not another of
$100.00 (available credit after both: $0.00).

### 8. What cannot be done
| Who | Asks for | The user is told |
|-----|----------|------------------|
| User 20 | A decision for user 30 | You do not have permission to do this. |
| Nobody signed in | A decision for user 20 | We could not tell who you are. Please sign in again. |
| User 20 | No amount | Enter the purchase amount. |
| User 20 | Amount "ten" | The purchase amount must be a number. |
| User 20 | $0.00 | The purchase amount must be greater than $0.00. |
| User 99 | Any decision | We could not find that user. |

In taking a loan, the checks of LOAN_APP-9 come first: for example, a loan of $49.99 with PAY_IN_4 by user 50 (who would be
declined) is told "This plan accepts purchases from $50.00 to $1,000.00.", not the decline.
