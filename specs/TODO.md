# To do

Things agreed to look at later. Nothing here is a ticket yet.

* [ ] (2026-12-16, Javier, from LOAN_APP-7) Let an operator see any customer's data. For now only the user sees their
  own, operators included.
* [ ] (2026-12-16, Javier, from LOAN_APP-7) Refuse decimals in the whole numbers of payment plans (today 4.5
  installments is read as 4). A ticket of its own.
* [ ] (2026-12-18, Javier) Ledger (roadmap feature 8): double-entry accounting of every money movement. Left out because
  the product is going to a simulation with no real money movements. Its specification is in
  `specs/out_of_scope_v1.md`, section 6.
* [ ] (2026-12-18, Javier, from LOAN_APP-9) Loan statuses `PAID_OFF` (all installments paid) and `REFUNDED` (fully
  refunded). Loans start with only `ACTIVE`; these come with the features that need them (payoff, refunds).
