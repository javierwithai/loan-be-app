Ticket state: NOT_STARTED

# LOAN_APP-13: List users

Type: feature, backend ticket. It is not in `specs/ROADMAP.md`; `specs/LOAN_APP-7_customers-and-merchants` left listing
users out of its scope.

## What it does
An operator sees all the registered users at once.

## Inputs
None besides who is asking.

## Output
A list of all the registered users, newest first. For each one, the same data as when a user is seen: number, first name,
last name, age, email, credit limit and registration date (UTC).

## State
* The service only reads the registered users. Nothing is changed.

## Rules
1. Every registered user is in the list, operators who registered as users included.
2. The list is returned whole: no pages and no filter.
3. The newest registration comes first. Of two users registered at the same moment, the one with the higher number comes
   first.
4. With no registered users, the list is empty.

## Who can do what
| What | Who |
|------|-----|
| List the users | An operator. |

It is an exception to "a user's data is for that user alone" (`specs/IMPORTANT_NOTES.md`): an operator sees every user's
data in this list. Seeing one other user, or their loans, stays as it is.

## What the user is told when it cannot be done
| When | The user is told |
|------|------------------|
| The user is not signed in | We could not tell who you are. Please sign in again. |
| The user is not an operator | You do not have permission to do this. |

## Out of scope
* Pages, filters, searching and choosing the order.
* An operator seeing one other user, or other users' loans (`specs/TODO.md`).
* Updating or deleting users.
* The screens (the webapp project).

## Examples
In these examples user 1 is an operator and users 20, 30, 40 and 50 are not. Each example starts on its own, with only
the users it names. Dates and times are in UTC.

The users of the examples:

| Number | First name | Last name | Age | Email | Credit limit | Registered |
|--------|------------|-----------|-----|-------|--------------|------------|
| 1 | Olga | Ruiz | 45 | olga@example.com | $1,500.00 | 2026-12-01 |
| 20 | Ana | García | 30 | ana@example.com | $1,500.00 | 2026-12-16 |
| 30 | Luis | Pérez | 18 | luis@example.com | $1,500.00 | 2026-12-18 |
| 40 | Marta | López | 120 | marta@example.com | $1,500.00 | 2026-12-10 |

### 1. Newest first
Users 20, 30 and 40 are registered. Operator 1 lists the users and gets, in this order:

| Number | First name | Last name | Age | Email | Credit limit | Registered |
|--------|------------|-----------|-----|-------|--------------|------------|
| 30 | Luis | Pérez | 18 | luis@example.com | $1,500.00 | 2026-12-18 |
| 20 | Ana | García | 30 | ana@example.com | $1,500.00 | 2026-12-16 |
| 40 | Marta | López | 120 | marta@example.com | $1,500.00 | 2026-12-10 |

The order is that of the registration, not of the numbers.

### 2. Operators are in the list
Users 1 and 20 are registered. Operator 1 lists the users and gets user 20 and then user 1.

### 3. Registered at the same moment
Users 20 and 50 are registered at exactly the same moment. Operator 1 lists the users and gets user 50 and then user 20.

### 4. Nobody is registered
| Who asks | Result |
|----------|--------|
| Operator 1 (not registered as a user) | An empty list. |

### 5. Who can list
Users 20 and 30 are registered.

| Who asks | Result |
|----------|--------|
| Operator 1 | Users 30 and 20. |
| User 20 | You do not have permission to do this. |
| User 99 (not registered) | You do not have permission to do this. |
| Nobody signed in | We could not tell who you are. Please sign in again. |

### 6. The list does not open a user's data
Users 20 and 30 are registered.

| Who asks | What | Result |
|----------|------|--------|
| Operator 1 | See user 20 | You do not have permission to do this. |
| User 30 | See user 20 | You do not have permission to do this. |
