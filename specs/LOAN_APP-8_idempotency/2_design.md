# LOAN_APP-8: Design

How `1_spec.md` is built (`docs/ARCHITECTURE.md`). The flow of an operation with a key:

* The operation's service runs in one database transaction
  * It checks the permission and validates what was sent (the key included)
  * It checks whether the key was already used
    * If it was: it throws `OperationAlreadyPerformedException`, and nothing was saved
  * It does the operation
  * It marks the key as used
    * If a simultaneous request marked it first: the unique constraint refuses it, the repository throws the same
      exception, and the transaction is rolled back, so the operation is undone too
  * It logs what it did

The first check is the usual case (a retry); the constraint is the safety net for two requests at the same time. Nothing
in the key's components knows about merchants, and nothing in the merchant's knows how keys are stored. Nested
transactions are not needed: we undo everything, not a part.

## MODELS

    object IdempotencyKey
      - value: String               (the text the caller sent; up to 64 characters; case matters)
      - createdAt: Instant          (UTC, whole seconds)

    object IdempotencyProperties    (in configuration, bound from app.idempotency)
      - keyLifetime: Duration       (24 hours)

### Exceptions (all `DomainException`)

    object OperationAlreadyPerformedException     (carries no key: it is chosen by the caller)

### Validator
`IdempotencyKeyValidator` (domain/validators), one per model, like the others:

| Property | Rule | ViolationRule | Sentence |
|----------|------|---------------|----------|
| `idempotencyKey` | not blank | `BLANK` | Send a request key. |
| `idempotencyKey` | at most 64 | `TOO_LONG` | The request key can have at most 64 characters. |

The key is about the request itself, like `Requesting-User-Id`, so it has no subject of its own: its problems travel in the
exception of the operation (`MERCHANT` for merchants), and the sentences do not depend on the subject.
* The domain property is `idempotencyKey`, and the advice names the field as the client sent it: `Idempotency-Key`.
* `ViolationMessages` words the field `Idempotency-Key` by itself, for every subject, like the fields that start with
  `Requesting-`: `REQUIRED` and `BLANK` are "Send a request key.", and `TOO_LONG` is "The request key can have at most 64
  characters."
* A missing key is the controller's: the header is required, so Spring detects it and the advice answers `REQUIRED`.

## API
All under `/v1`. Only what changes.

### POST /v1/merchants
Gets the header `Idempotency-Key` (required, text). The body does not change.

| OUT | Name | When |
|-----|------|------|
| 201 | Created | As before. |
| 400 | `VALIDATION_FAILED` | As before; also the key is missing, blank or longer than 64 characters. |
| 403 | `FORBIDDEN` | As before. |
| 409 | `OPERATION_ALREADY_PERFORMED` (new) | "The operation has already been performed." |

`ProblemCode.OPERATION_ALREADY_PERFORMED` has status 409 (a conflict with the state, `ARCHITECTURE.md`, ROUTE DEFINITION).
The advice answers it and `refusalForLog` logs it at WARN with the code and the user, never the key.

## Ports
| IN port | Input | Output |
|---------|-------|--------|
| `MarkOperationPerformed` | `key: String` | nothing. Throws `OperationAlreadyPerformedException`. |
| `CheckOperationNotPerformed` | `key: String` | nothing. Throws `OperationAlreadyPerformedException`. |

| OUT port | Input | Output |
|----------|-------|--------|
| `FindIdempotencyKey` | `key`, `expiredBefore: Instant` | `found: Boolean` (only a key not expired counts) |
| `SaveIdempotencyKey` | the `IdempotencyKey` and the `expiredBefore: Instant` | nothing. Throws `OperationAlreadyPerformedException`. |

`RegisterMerchant.Input` gains `idempotencyKey: String`.

## Services
* `CheckOperationNotPerformedService`
  * It works out `expiredBefore`: the time now, from the injected `Clock`, minus the key lifetime (24 hours)
  * It asks `FindIdempotencyKey`
  * If the key was found, it throws `OperationAlreadyPerformedException`
* `MarkOperationPerformedService`
  * It builds the `IdempotencyKey` with the time now, from the `Clock`: that time is what tells later when the key is
    24 hours old
  * It calls `SaveIdempotencyKey`
  * It is `@Transactional(MANDATORY)`: it joins the transaction of the operation that calls it, and fails loudly if
    there is none (a key saved alone would stay even if the operation failed)
* `IdempotencyKeyValidator` is not a service: the operation's service calls it and the values' validator, each returns
  its problems, and the service joins them and throws one exception, so that all the problems of the step come together
* `RegisterMerchantService`, in this order
  * `requireOperator`
  * validate the key and the values
  * `CheckOperationNotPerformed`
  * save the merchant
  * `MarkOperationPerformed`
  * log "Merchant registered"

## Repository (`repository/idempotencykey`)
* Table `idempotency_key` (migration `V4`)
  * `key_value VARCHAR(64)`, with a case-sensitive collation (`utf8mb4_0900_bin`); the column is not called `key`,
    which MySQL reserves
  * `created_at DATETIME`
  * primary key `key_value`
* `find`: is there a row for that key with `created_at` after `expiredBefore`?
* `save`, in the caller's transaction
  * It deletes the row of that key if it is expired (`created_at <= expiredBefore`), so an expired key can
    be used again
  * It does `saveAndFlush` of the new row
    * If the database refuses it as a duplicate (`DataIntegrityViolationException`), it throws
      `OperationAlreadyPerformedException`
* Two requests at the same time
  * The second insert waits for the first transaction
    * If the first committed: the insert fails, and the second is undone
    * If the first was rolled back: the insert goes on
  * Two requests that find an expired key: the second delete finds the row new and not expired, and its insert fails

## Limits
* Only changes made inside the database transaction are undone. An operation that calls something outside it (the
  payment provider, 9.6 of the roadmap) cannot be undone by this: the feature that does it will need its own answer.
* Two simultaneous requests with the same key both do the work, and one undoes it. The merchant table's ids do not go
  back, so the number of the undone one is skipped.
* The key is not tied to a caller or to an operation: a key used by one caller, or for one operation, is "already
  performed" for any other (rules 2 and 5 of the spec). Two callers that choose the same key, such as "order-1", get in
  each other's way, so callers should make them up at random (a UUID).

## POINTS TO DISCUSS
1. (Agreed: no nested transactions; one transaction, undone as a whole by the exception.)
2. (Agreed: the key is stored alone, with no caller.)
3. (Agreed: the service calls both validators, which return their problems, joins the two lists and throws one
   `ValidationFailedException`, so the key's and the values' problems are told together.)
4. (Agreed: the check goes in the operation's service, after the validation, and `MarkOperationPerformed` at the end.
   `RegisterMerchantService` and its existing tests change, with permission.)
5. (Agreed: the code `OPERATION_ALREADY_PERFORMED`, status 409.)
6. (Agreed: a skipped merchant id is acceptable; it only happens with two simultaneous requests.)
