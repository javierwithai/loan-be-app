# Out of scope for version 1

Decisions to leave out of the first version, with the reason and what adding each one later would involve. The features
of `ROADMAP.md` also have their own "Out of scope" lines, for the small things that only concern that feature. This file
holds the decisions that were discussed and dropped on purpose, so that nobody has to ask again why they are missing.

## 1. Partial payments of an installment
**What it is:** paying less than the full amount of an installment (for example $10.00 of $25.00) and the rest later.

**Decision (roadmap feature 9):** each installment is paid completely, or the whole loan is paid off early (feature 10).

**Why:** a partly paid installment needs a new installment status, a rule about what the money pays first (interest or
principal), and more cases in the automatic collection (12), the refunds (11) and the ledger (8).

**To add it later:** a new status for the installment, an allocation rule, a change in what "overdue" means, and a new
kind of payment in the collection job. The better first step is "extra payment toward the loan", not "less than due".

## 2. Giving back interest already paid when there is a refund
**What it is:** when a merchant refunds part of a purchase, the customer would also get back the part of the interest
already paid that corresponds to the refunded amount.

**Decision (roadmap feature 11):** nothing already paid is given back as interest. The refund reduces what the customer
owes from now on, and the remaining installments are recalculated on the lower balance.

**Why:** the interest was fair when it was charged (the customer had the money during that time), and returning it needs
another calculation and another kind of ledger movement.

**To add it later:** a calculation of the interest that belongs to the refunded amount, a ledger movement for it, a rule for
how it reaches the customer (cash or a lower next installment), and new examples for the refund tests.

## 3. Container image and deployment (roadmap feature 17)
**Decision:** not now. It also needs the line in `docs/STACK.md` that says no Docker image is built for the service to
change.

## 4. Plain-language loan explanation with an LLM (roadmap feature 18)
**Decision:** not now. The core of the service comes first.

## 5. Domain events (roadmap feature 13)
Other systems can learn what happened, without losing events.

**Requirements**
1. Events: `LoanCreated`, `PaymentSucceeded`, `PaymentFailed`, `InstallmentOverdue`, `LoanPaidOff`, `LoanRefunded`
   (the last one is added when refunds are built, 11). Each has: `eventId`, `type`, `occurredAt`, the id of what changed and its data.
2. The event is saved in an `outbox` table in the same transaction as the change that causes it (the transactional
   outbox pattern), so there is never a change without its event or an event without its change.
3. A publisher reads the pending events in order and sends them to an OUT port (a fake publisher that writes the event
   to the log; a real queue can replace it later). After it succeeds, the event is marked as sent.
4. Delivery is at least once. Each event carries its `eventId` so a consumer can ignore duplicates.
5. Events of the same loan are sent in the order they happened.
6. Several instances can run the publisher: no event is sent by two of them at the same time.
7. The request id and trace id of the request that caused the event are saved with it (`docs/ARCHITECTURE.md`, TRACING).

**Out of scope:** a real message broker, consumers, event versioning.

**Decision:** not in version 1. The service is complete without it. It was meant for other systems to learn what
happened, and there are none yet.

**To add it later:** the requirements above, plus the events that refunds (11) and automatic collection (12) would
publish, and, if wanted, a loan history (15) that reads the events instead of the stored data.

## 6. Ledger (roadmap feature 8)
Every money movement is written as double-entry accounting, so each cent can be traced.

**Decision:** not now. The product is going to a simulation in which no real money moves (`ROADMAP.md`), so nothing needs
to be traced. It is in `TODO.md` in case real movements come.

**Requirements**
1. A ledger entry has: `id`, `loanId`, `type`, `debitAccount`, `creditAccount`, `amount`, `createdAt`, and the id of the
   operation that caused it (a payment, a refund...).
2. Accounts: `CUSTOMER_RECEIVABLE_PRINCIPAL`, `CUSTOMER_RECEIVABLE_INTEREST`, `MERCHANT_PAYABLE`, `CASH`,
   `INTEREST_INCOME`.
3. Movements: loan creation (the merchant is owed the amount; the customer owes principal and interest), payment
   (cash in, receivable down), refund (the reverse).
4. Entries are only added, never changed or deleted. A mistake is corrected with a new, opposite entry.
5. Invariants, checked by tests and by a consistency query: the debits and the credits of every operation are equal; for
   every loan, what the customer owes equals the unpaid principal and interest of its schedule (checked once loans exist,
   in 7).
6. Written in the same transaction as the operation that causes it.
7. `GET /v1/loans/{loanId}/ledger` (operator, see 16) lists the entries of a loan.

**Out of scope:** reports, accounting periods, exports.
