Ticket state: NOT_STARTED

# LOAN_APP-8: Idempotency

Type: feature, backend ticket. It is feature 5 of `specs/ROADMAP.md` (step 4 of the suggested order). DRAFT: the open questions
are all answered; what is left is the review of the whole text before it is agreed.

## What it does
Retrying a request that changes something never does it twice. A caller that did not get an answer (a lost connection, a
timeout) can send the same request again, with the same request key. If the first one was done, the service does not do it
again: it tells the caller that the operation was already performed.

The service does not keep the answer it gave. What an operation answers when it is repeated, if something different is
needed, is decided by each operation.

The mechanism is general: later features (creating a loan, paying, refunding) will use it. In this ticket it is applied
to one existing operation, the registration of a merchant, so that it works end to end. The mechanism is built first and
works on its own; applying it to that operation is the last step of the ticket.

## Inputs
* **Request key**: a text of up to 64 characters that the caller makes up and sends with the request.
* The request itself (what the operation already needs).

## Output
* The first time a key is used, the operation is done and the caller gets its answer, as it does today.
* When the key of an operation that was done is used again, nothing is done, and the caller is told that the operation was
  already performed.

## State
* The service remembers, for each operation that was done, its key and who sent it. It does not remember the answer.
* A key is remembered for 24 hours; after that it can be used again as new.

## Rules
1. Operations that need a request key are rejected without one.
2. Keys belong to the caller: two callers can use the same key without affecting each other.
3. Only an operation that was done keeps its key. If it was refused (for example, a blank name) or failed, the key is
   free: the caller can use it again.
4. Two requests with the same key that arrive together: one is done, and the other is told that the operation was already
   performed, and nothing of it is kept. They are never both done.
5. The key alone decides: the request is not compared, so a key used for another request is also told that the
   operation was already performed.

## Who can do what
Nothing new: the key is asked of whoever already does the operation. In this ticket, that is an operator registering a
merchant.

## What the user is told when it cannot be done
Nothing is saved in these cases. The problems come in the order of LOAN_APP-7, with the key in the same steps as the rest
of what was typed:

1. The user is not signed in.
2. What was typed cannot be read: something is missing, the request key included.
3. The user is not allowed to do it.
4. What was typed breaks a rule: the request key is too long, or what the operation already checks.
5. The operation was already performed. This comes last: a request that is refused for any other reason is told that
   reason, whether or not its key was used before (rule 3).

| When | The user is told |
|------|------------------|
| The request key is missing or blank | Send a request key. |
| The request key is longer than 64 characters | The request key can have at most 64 characters. |
| The key belongs to an operation that was already performed | The operation has already been performed. |

The other cases are those of the operation (for merchants, LOAN_APP-7).

## Out of scope
* Applying it to other operations (registering users and creating payment plans stay as they are; loans, payments and
  refunds are later features).
* Deleting the expired keys (`specs/TODO.md`): they are ignored, and stay stored.

## Open questions (to discuss one at a time)
1. (Agreed: registering a merchant, as the last step; the mechanism comes first.)
2. (Agreed: the answer is not remembered; a repeated key only gets "already performed", and only for operations that were
   done. See rule 3.)
3. (Agreed: both are processed, and the one that finds the key already taken is undone and told "already performed". The
   second does not wait or ask for a retry. How it is built is for 2_design.md.)
4. (Agreed: the request is not compared. The same key with a different request is also told "already performed".)
5. (Agreed: expired keys are only ignored, not deleted; deleting them is in `specs/TODO.md`.)

## Examples
In these examples today is December 17, 2026 (UTC), user 1 is an operator and user 20 is not. Each example starts from
what the previous ones did.

### 1. A retry is not done twice
Operator 1 registers the merchant "Book Store" with key "order-1" and gets merchant 1. The answer is lost, and operator 1
sends the same request with key "order-1" again:

* They are told: The operation has already been performed.
* There is only one merchant, number 1.

### 2. Keys
| Operator 1 registers a merchant with | The user is told |
|--------------------------------------|------------------|
| no key | Send a request key. |
| a blank key | Send a request key. |
| a key of 65 characters | The request key can have at most 64 characters. |
| a key of 64 characters | Registered. |

### 3. The key decides, not the request
After example 1, operator 1 registers "Pen Shop" with key "order-1". They are told: The operation has already been
performed. "Pen Shop" is not registered.

### 4. A refused request keeps no key
Operator 1 registers a merchant with a blank name and key "order-2", and is told: Enter a name. Then they register "Pen
Shop" with key "order-2" and it is registered, with the next number.

### 5. Keys belong to the caller
Operator 1 has used key "order-1" (example 1). Another operator, user 2, registers "Toy Store" with key "order-1" and it
is registered.

### 6. Who is told what first
| Who | What | The user is told |
|-----|------|------------------|
| Nobody signed in | Register a merchant with key "order-1" | We could not tell who you are. Please sign in again. |
| User 20 | Register a merchant with key "order-1" | You do not have permission to do this. |
| Operator 1 | Register a merchant with no name and no key | Send a request key. |
| Operator 1 | Register a merchant with no name and key "order-1" | Enter a name. |

### 7. Expired keys
Operator 1 used key "order-1" on December 17. On December 18, 24 hours later or more, they register "Ink Store" with key
"order-1" and it is registered. Less than 24 hours later, they are told: The operation has already been performed.

### 8. Two requests together
Operator 1 sends two requests at the same time with key "order-3", for "Shoe Store". One registers it; the other is told:
The operation has already been performed. There is only one "Shoe Store".
