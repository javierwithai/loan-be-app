Ticket state: NOT_STARTED

# LOAN_APP-9: Loans

Type: feature, backend ticket. It is feature 7 of `specs/ROADMAP.md`. It goes before the credit decision (LOAN_APP-10)
and the loan state on a date (the simulation), which need loans to exist.

DRAFT: to be reviewed. The examples are written by the agent once the rest is agreed.

## What it does
A user picks a payment plan for a purchase from a merchant, and a loan is created for them, with its schedule of
installments exactly as the quote showed it (LOAN_APP-6), starting today. The user can then see their loans.

Nothing is charged: no real money moves.

## Inputs
To create a loan (a signed-in user, for themself):

1. **User**: the number of the user who takes the loan: the signed-in user. Required.
2. **Merchant**: the number of a registered merchant. Required.
3. **Amount**: in dollars and cents. Required. Greater than $0.00, and within what the plan accepts.
4. **Payment plan**: the code of one of the plans. Required.
5. **Start date**: the day the loan starts. Optional: if it is not given, it is the day the request arrives (today). It
   cannot be before today.

To see a loan: its number. To list loans: the user's number.

## Output
| Asked for | The user gets |
|-----------|---------------|
| Creating a loan | The loan: its number, the user, the merchant, the plan's terms as they were when the loan was created, the amount, the start date, its status, the installments (number, due date, principal, interest, total and state) and when it was created. |
| Seeing a loan | The same. |
| Listing a user's loans | All the user's loans, newest first. |

## State
* Loans and their installments are durable.
* The schedule is saved as it was quoted and is never recalculated. A later change to the plan does not touch loans
  already created.
* A loan has a status: active. (The others, paid off and refunded, are in `specs/TODO.md`.)
* An installment has a state: paid, not paid, or none. A new loan's installments have none: the state has no meaning
  until the simulation decides it.

## Rules
6. Creating a loan is safe to repeat with the same request key (see `specs/IMPORTANT_NOTES.md`, Request keys).
7. Nothing is saved unless the whole loan is: the loan and all its installments, or nothing.
8. The same inputs give the same schedule as the quote does, with the start date of the loan.
9. The credit decision (LOAN_APP-10) is not part of this ticket: until it exists, every loan is accepted.

## Who can do what
| What | Who |
|------|-----|
| Create a loan | A signed-in user, for themself. |
| See a loan | Only the user it belongs to. |
| List loans | Only the user whose loans they are. |

## What the user is told when it cannot be done
Nothing is saved in these cases. The problems come in this order, as in LOAN_APP-7 and LOAN_APP-8, and all those of one
step are told at once:

1. The user is not signed in.
2. What was typed cannot be read: something is missing (the request key included), the amount is not a number, or the
   start date is not a date.
3. The user is not allowed to do it.
4. What was typed breaks a rule: the amount is not greater than $0.00, the start date is before today, the request key
   is too long.
5. The request key was already used by an operation that was done.
6. Who and where: the user is not registered, the merchant does not exist.
7. The plan: it does not exist, it is retired, the amount is outside its limits, or the purchase is too small to split
   (the same as in LOAN_APP-6).

| When | The user is told |
|------|------------------|
| The user is not signed in | We could not tell who you are. Please sign in again. |
| The user is not allowed | You do not have permission to do this. |
| The merchant is missing | Choose a merchant. |
| The amount is missing | Enter the purchase amount. |
| The amount is not a number | The purchase amount must be a number. |
| The amount is not greater than $0.00 | The purchase amount must be greater than $0.00. |
| The plan is missing | Enter the payment plan. |
| The start date is not a date | Choose a valid start date. |
| The start date is before today | The start date cannot be in the past. |
| The request key is missing or blank | Send a request key. |
| The request key is longer than 64 characters | The request key can have at most 64 characters. |
| The request key was already used by an operation that was done | The operation has already been performed. |
| The signed-in user is not registered | We could not find that user. |
| No merchant has that number | We could not find that merchant. |
| No plan has that code | We could not find that payment plan. |
| The plan is retired | This plan is not offered any more. |
| The amount is outside the plan's limits | This plan accepts purchases from $50.00 to $1,000.00. (with that plan's limits) |
| An installment would pay $0.00 or less of the purchase | The purchase is too small to split with this plan. |
| Seeing a loan that does not exist, or is another user's | We could not find that loan. |
| Asking for another user's loans or loan | You do not have permission to do this. |

The sentences in this table are proposed (most are those of LOAN_APP-6, -7 and -8): to be reviewed.

## Out of scope
* The credit decision (LOAN_APP-10).
* Charging, payments, payoff, refunds, automatic collection.
* Deciding the state of an installment: the loan state on a date (the simulation, LOAN_APP-11) sets it.
* Changing the plan of a loan, transferring loans.
* Paging or filtering the list of loans.

## Examples
In these examples today is December 18, 2026 (UTC). User 20 and user 30 are registered; user 99 is not. Merchant 1 is
"Book Store". The plans are PAY_IN_4 (4 installments every 14 days, no interest, purchases from $50.00 to $1,000.00),
MONTHS_3 (3 monthly installments, no interest, the same limits) and OLD_PLAN (retired). Each example starts from what
the previous ones did.

### 1. A loan is created
User 20 takes a loan of $100.00 with PAY_IN_4 at Book Store, with key "k-1" and no start date (so it starts today), and gets
loan 1:

| Loan | User | Merchant | Plan | Amount | Start date | Status | Created |
|------|------|----------|------|--------|------------|--------|---------|
| 1 | 20 | 1 | PAY_IN_4, 4 installments every 14 days, no interest | $100.00 | 2026-12-18 | active | 2026-12-18 |

| Installment | Due | Pays the purchase | Interest | Total | State |
|-------------|-----|-------------------|----------|-------|-------|
| 1 | 2027-01-01 | $25.00 | $0.00 | $25.00 | none |
| 2 | 2027-01-15 | $25.00 | $0.00 | $25.00 | none |
| 3 | 2027-01-29 | $25.00 | $0.00 | $25.00 | none |
| 4 | 2027-02-12 | $25.00 | $0.00 | $25.00 | none |

### 2. The schedule is the quote's
User 20 takes a loan of $300.00 with MONTHS_3, with key "k-2". It starts on December 18, fewer than 15 days before the end
of the month, so the first installment is due on January 31:

| Installment | Due | Total |
|-------------|-----|-------|
| 1 | 2027-01-31 | $100.00 |
| 2 | 2027-02-28 | $100.00 |
| 3 | 2027-03-31 | $100.00 |

With a start date of January 5, 2027, the same loan would start on that day and be due on January 19, February 2, February
16 and March 2.

### 3. A retry is not done twice
User 20 sends example 1 again with key "k-1": they are told "The operation has already been performed." and there is
still one loan with that key.

### 4. Seeing and listing
| Who asks | What | Result |
|----------|------|--------|
| User 20 | Their loans | Loan 2, then loan 1 (newest first). |
| User 20 | Loan 1 | The loan of example 1. |
| User 30 | Their loans | None. |
| User 30 | Loan 1 as their own | We could not find that loan. |
| User 30 | The loans of user 20 | You do not have permission to do this. |
| Nobody signed in | Loans of user 20 | We could not tell who you are. Please sign in again. |

### 5. What cannot be done
| Who | Asks for | The user is told |
|-----|----------|------------------|
| User 20 | A loan for user 30 | You do not have permission to do this. |
| User 20 | No merchant, no amount, no plan, no key (no start date is fine) | Choose a merchant. Enter the purchase amount. Enter the payment plan. Send a request key. |
| User 20 | Amount "ten" | The purchase amount must be a number. |
| User 20 | $0.00 | The purchase amount must be greater than $0.00. |
| User 20 | Start date "soon" | Choose a valid start date. |
| User 20 | Start date December 17, 2026 | The start date cannot be in the past. |
| User 20 | Merchant 99 | We could not find that merchant. |
| User 99 | Any loan | We could not find that user. |
| User 20 | Plan "NOPE" | We could not find that payment plan. |
| User 20 | OLD_PLAN | This plan is not offered any more. |
| User 20 | $49.99 with PAY_IN_4 | This plan accepts purchases from $50.00 to $1,000.00. |
| User 20 | $50.00 and $1,000.00 with PAY_IN_4 | Both are accepted. |

Nothing is saved in any of them.

### 6. Two at the same time
User 20 sends two requests together with the same key: one loan is created, and the other is told the operation was
already performed. With a failure halfway (for example, the plan is retired in between), no loan and no installment is
saved.
