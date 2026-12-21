# LOAN_APP-13: Design

How `1_spec.md` is built (`docs/ARCHITECTURE.md`).

## MODELS
No new model and no new exception: `User` is listed as it is, and a caller who is not an operator gets the existing
`ForbiddenException`. There are no values to validate.

## API
### GET /v1/users
Headers: `Requesting-User-Id` (number).

The answer is a list of the existing `UserResponse`:

    object UserResponse
      - id: Long
      - firstName: String
      - lastName: String
      - age: Int
      - email: String
      - creditLimit: Long      (cents)
      - createdAt: Instant     (UTC, whole seconds)

| OUT | Name | When |
|-----|------|------|
| 200 | OK | `List of UserResponse`, `createdAt` descending, then `id` descending (empty when there are none) |
| 400 | `VALIDATION_FAILED` | Header missing or not a number. |
| 403 | `FORBIDDEN` | The requesting user is not an operator. |

* `ListUsersController`, one controller per endpoint, on `USERS_PATH`, with the existing `UserAdapter`.

## Ports
| IN port | Input | Output |
|---------|-------|--------|
| `ListUsers` | `requestingUserId` | `users: List of User` |

| OUT port | Input | Output |
|----------|-------|--------|
| `FindUsers` | nothing (an empty input object: a port has one input object) | `users: List of User`, newest first |

## Service
`ListUsersService` (read-only): `OperatorAuthorization.requireOperator(requestingUserId)`, then `FindUsers`.

## Repository (`repository/user`)
`UserRepository` also implements `FindUsers`, with a query of `UserJpaRepository` ordered by creation date and id, both
descending. No migration.

## Logging
Nothing new: listing decides nothing, `RequestLogFilter` logs the call and the advice logs a refusal. No personal data is
written.

## Documentation
OpenAPI annotations on `ListUsersController`, with every answer of the table above.
