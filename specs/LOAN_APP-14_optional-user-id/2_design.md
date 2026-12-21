# LOAN_APP-14: Design

How `1_spec.md` is built (`docs/ARCHITECTURE.md`). Only what changes from `LOAN_APP-7` is here.

## Decision
The database assigns the number: `user.id` becomes `AUTO_INCREMENT`, with the counter at 501. With InnoDB, an insert with
an explicit id above the counter moves the counter past it, and one below it does not touch it. That gives requirements
1 to 4 with no code of our own, and no race between two requests. (MySQL 8 keeps the counter across restarts.) A failed
insert (a duplicate email) uses up a number: requirement 5.

## MODELS
    object UserValues         (unchanged)

    object RegisterUser       (IN port input)
      - userId: Long?         (null: the service assigns it)
      - values: UserValues

    object SaveUser           (OUT port input)
      - userId: Long?         (null: the database assigns it)
      - values and createdAt as now

    object User               (unchanged: its id is never null once saved)

## API
### POST /v1/users
    object RegisterUserRequest
      - id: Long?             (now optional: not required, null when absent)
      - firstName, lastName, age, email as now

* The rest of the endpoint, its answers and its errors do not change. `VALIDATION_FAILED` is no longer answered for a
  missing `id`; one that is present and not a number still is.
* `UserResponse.id` is the number given or assigned, and `Location` carries it.

## Services
* `RegisterUserService`: validate; pass the `id` as it came (null or not) to `SaveUser`; return the user with the id the
  repository gives back.

## Repository (`repository/user`)
* `V6__user_id_auto_increment.sql`:
  * `ALTER TABLE user MODIFY id BIGINT NOT NULL AUTO_INCREMENT`, then `ALTER TABLE user AUTO_INCREMENT = 501`.
  * `V3` is not edited (a migration already applied).
  * If a database already holds a user above 500, MySQL keeps the counter past it: it never lowers it below `max(id)+1`.
* One entity cannot do both: with `GenerationType.IDENTITY` Hibernate refuses to persist an entity that already has an id.
  So a user with an id keeps the entity path (insert, never merge), and a user without one is inserted with a native
  query in `UserJpaRepository` that leaves the id out, followed by `SELECT LAST_INSERT_ID()` in the same transaction.
  The V6 migration switches the foreign key checks off while it changes `user.id` (`loan.user_id` refers to it).
* A duplicate primary key or email becomes its domain exception, as now.

## Docs to change when it is implemented
* `specs/IMPORTANT_NOTES.md`, "Users, customers and operators" and "Registering a user": the login application no longer
  has to assign the id.
* `docs/ARCHITECTURE.md`, if it mentions that the id is not generated.
* README's example for registering a user, if it sends the id.

## Logging
* `User {} registered` as now, with the assigned id.
