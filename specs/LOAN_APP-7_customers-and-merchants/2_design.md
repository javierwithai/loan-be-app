# LOAN_APP-7: Design

How `1_spec.md` is built (`docs/ARCHITECTURE.md`). We handle users; for the time being a customer is a user who is not
an operator. A user's id is assigned by the login application and comes in the request.

## MODELS

    object User
      - id: Long              (assigned by the login application)
      - firstName: String
      - lastName: String
      - age: Int              (years, as given at registration)
      - email: String         (as typed)
      - creditLimit: Long     (cents)
      - createdAt: Instant    (UTC, whole seconds)

    object UserValues     (what the validator checks)
      - firstName: String
      - lastName: String
      - age: Int
      - email: String

    object Merchant
      - id: Long
      - name: String
      - createdAt: Instant    (UTC, whole seconds)

    object MerchantValues
      - name: String

    object DefaultCreditLimit
      - cents: Long           (greater than 0)

### Exceptions (all `DomainException`)

    object UserNotFoundException          - userId: Long
    object UserAlreadyRegisteredException - userId: Long
    object EmailAlreadyRegisteredException    (carries no email: it is personal data)
    object MerchantNotFoundException          - merchantId: Long

### Validators
| Property | Rule | ViolationRule | Sentence |
|----------|------|---------------|----------|
| `firstName` | not blank | `BLANK` | Enter a name. |
| `firstName` | at most 100 | `TOO_LONG` | The name can have at most 100 characters. |
| `lastName` | not blank | `BLANK` | Enter a last name. |
| `lastName` | at most 100 | `TOO_LONG` | The last name can have at most 100 characters. |
| `firstName`, `lastName`, `email`, merchant `name` | no emojis | `HAS_EMOJI` (new) | The name / last name / email address cannot contain emojis. |
| `age` | 18 or more | `AT_LEAST` (new, `min`) | You must be at least 18 years old. |
| `age` | 120 or less | `AT_MOST` (new, `max`) | Enter a valid age. |
| `email` | not blank | `BLANK` | Enter an email address. |
| `email` | `text@text.text` without spaces, at most 254 | `INVALID_FORMAT` | Enter a valid email address. |
| merchant `name` | not blank, at most 100 | `BLANK`, `TOO_LONG` | As for `firstName`. |

`UserValidator` and `MerchantValidator`, one per model, report all problems at once. An emoji is any character matching
`\p{IsExtended_Pictographic}` or `\p{IsEmoji_Presentation}` (this also refuses © ® ™), or the keycap mark
`\u20E3`.

## API
All under `/v1`. `Requesting-User-Id` is a number, required by every endpoint but `POST /v1/users`, which is open. It
must be reachable only by the login application: whoever can call it can register any id, an operator's included.

### POST /v1/users
    object RegisterUserRequest
      - id: Long?
      - firstName: String?
      - lastName: String?
      - age: Decimal?        (a decimal, so that 18.5 can be told from 18)
      - email: String?

(All nullable so that a missing field can be told apart; all are required.)

    object UserResponse
      - id: Long
      - firstName: String
      - lastName: String
      - age: Int
      - email: String
      - creditLimit: Long     (cents)
      - createdAt: Instant

| OUT | Name | When |
|-----|------|------|
| 201 | Created | `UserResponse`, `Location: /loan-app/v1/users/{id}` |
| 400 | `VALIDATION_FAILED` | Body or a field missing or unreadable; a value breaks a rule. |
| 409 | `USER_ALREADY_REGISTERED` | "You are already registered." |
| 409 | `EMAIL_ALREADY_REGISTERED` | "That email address is already registered." |

### GET /v1/users/{userId}
| OUT | Name | When |
|-----|------|------|
| 200 | OK | `UserResponse` |
| 400 | `VALIDATION_FAILED` | Header missing; header or id not a number. |
| 403 | `FORBIDDEN` | The id is not the requesting user's, whether it exists or not. |
| 404 | `USER_NOT_FOUND` | "We could not find that user." |

### POST /v1/merchants
    object RegisterMerchantRequest
      - name: String?

    object MerchantResponse
      - id: Long
      - name: String
      - createdAt: Instant

| OUT | Name | When |
|-----|------|------|
| 201 | Created | `MerchantResponse`, `Location: /loan-app/v1/merchants/{id}` |
| 400 | `VALIDATION_FAILED` | Header, body or field missing or unreadable; a value breaks a rule. |
| 403 | `FORBIDDEN` | Not an operator. |

### GET /v1/merchants/{merchantId}
| OUT | Name | When |
|-----|------|------|
| 200 | OK | `MerchantResponse` |
| 400 | `VALIDATION_FAILED` | Header missing; header or id not a number. |
| 403 | `FORBIDDEN` | Not an operator. |
| 404 | `MERCHANT_NOT_FOUND` | "We could not find that merchant." |

### Reading the request
* One controller per endpoint, with `Register...RequestValidator` for the missing fields and an adapter per resource.
* A missing or wrong header, and 403, keep the sentences the service already uses.
* `age`: the request validator refuses decimals (18.5 would otherwise be silently read as 18). "thirty" and 18.5 are
  `INVALID`, with the sentence "The age must be a whole number."; missing is "Enter your age." Only age changes: payment
  plans are a separate item (`specs/TODO.md`).
* The order of the spec is the one of `ARCHITECTURE.md`: the header (Spring), then the request validator, then the
  service (authorization, values, what is already registered).
* The request's `id` is in the body; a missing one reads "We could not tell who you are. Please sign in again."

### Error messages: a subject for every problem
Today `ViolationMessages` words a field by its name alone, and `name` means a plan's name. Every resource is now treated
the same way, with no default:

    enum Subject            PAYMENT_PLAN, QUOTE, USER, MERCHANT
    object FieldViolation
      - subject: Subject    (not sent to the client)
      - field: String
      - code: Code
      - params: Map

* Each subject has its own labels and sentences; `ViolationMessages` picks them by subject, then by field. The
  sentences about the request itself (who is asking, an unreadable body) are the same for all.
* `Subject` is in the domain: `ValidationFailedException` carries it, set by each validator. In the controller, each
  request validator sets it, and the advice takes it from the endpoint for the errors Spring detects.
* It is a structural change (no message and no response changes), so it is the first task, in its own commit.
* It changes existing tests (16 files build these objects or read the messages): they gain the subject, and their
  expected sentences stay as they are. The list of changes is approved before any test is touched.

## Ports
| IN port | Input | Output |
|---------|-------|--------|
| `RegisterUser` | `userId`, the `UserValues` | `user: User` |
| `GetUser` | `requestingUserId`, `userId` | `user: User` |
| `RegisterMerchant` | `requestingUserId`, the `MerchantValues` | `merchant: Merchant` |
| `GetMerchant` | `requestingUserId`, `merchantId` | `merchant: Merchant` |

| OUT port | Input | Output |
|----------|-------|--------|
| `SaveUser` | `user: User` | `user: User`. Throws the two "already registered" exceptions. |
| `FindUser` | `userId` | `user: User?` |
| `SaveMerchant` | the values and `createdAt` | `merchant: Merchant` (with its id) |
| `FindMerchant` | `merchantId` | `merchant: Merchant?` |

## Services (one per IN port)
* `RegisterUserService`: validate; build the user with the default limit and the `Clock`; `SaveUser`. It does not look
  the id up first: the database refuses a duplicate anyway, and reports the id (the primary key) before the email.
* `GetUserService`: `requireSelf`; find, or not found.
* `RegisterMerchantService`: `requireOperator`; validate; save.
* `GetMerchantService`: `requireOperator`; find, or not found.

## Authorization
* New `UserAuthorization.requireSelf(requestingUserId, userId)`: `ForbiddenException` if they differ.
* `OperatorAuthorization` as it is.

## Repository (`repository/user`, `repository/merchant`)
* `V3__create_user_and_merchant.sql`:
  * `user`: `id BIGINT` primary key (not generated), `first_name`, `last_name` `VARCHAR(100)`, `age INT`, `email
    VARCHAR(254) COLLATE utf8mb4_0900_as_ci` unique (ignores capitals, not accents), `credit_limit BIGINT`, `created_at
    DATETIME`. All `NOT NULL`; checks `age BETWEEN 18 AND 120`, `credit_limit >= 0`.
  * `merchant`: `id BIGINT AUTO_INCREMENT`, `name VARCHAR(100)`, `created_at DATETIME`.
* The user entity must always insert, never merge (`Persistable`): with an id we assign, a plain `save` would
  overwrite the existing user.
* A duplicate primary key or email becomes its domain exception, so two requests at once end with one success.

## Configuration
* `app.users.default-credit-limit` (cents), bound to `UserProperties`, whose default is 150000; a configuration class
  builds `DefaultCreditLimit`.

## Logging
* `User {} registered` and `Merchant {} registered by user {}`. Never names, age or email.
* Refusals by the advice, as usual. Hibernate's own error lines (`org.hibernate.orm.jdbc.error`) carry the duplicate
  email, so they are switched off; a test checks that the email does not reach the logs.

## Documentation
OpenAPI annotations on the four controllers and their DTOs, with every answer of the tables above.
