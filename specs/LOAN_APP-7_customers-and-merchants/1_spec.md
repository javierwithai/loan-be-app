Ticket state: IN_PROGRESS

# LOAN_APP-7: Customers and merchants

Type: feature, backend ticket. It is feature 2 of `specs/ROADMAP.md` (step 3 of the suggested order).

## What it does
The service gets to know the two parties of a purchase: the customer, who buys and pays in installments, and the
merchant, the business that sells. Both are kept small: only what later features need (credit decisions, checkout,
loans).

The service handles users. For the time being, a customer is a user who is not an operator. Anyone can create their own
user: they do it in the login application (another system), which keeps the password, gives them their user number and
registers them here with that number and the rest of their data. This service never gets the password.

A signed-in user can see their own data. Operators register merchants and see them. Merchants are not users and cannot
register themselves.

## Inputs
To register a user (no one needs to be signed in):

* **User number**: required, given by the login application.
1. **First name**: required, not blank, at most 100 characters, no emojis.
2. **Last name**: required, not blank, at most 100 characters, no emojis.
3. **Age**: required, a whole number, from 18 to 120.
4. **Email**: required, shaped like an email address, at most 254 characters, no emojis.

To register a merchant (an operator):

5. **Name**: required, not blank, at most 100 characters, no emojis.

To see a user or a merchant: its number.

## Output
| Asked for | The user gets |
|-----------|---------------|
| A user | Its number, first name, last name, age, email, credit limit and registration date (UTC). |
| A merchant | Its number, name and registration date (UTC). |

## State
* The service remembers the users and the merchants. In this ticket neither is changed or deleted.
* A user's number is the one the login application gave. A merchant gets a number of its own.

## Rules
6. A user number is registered only once, also when two attempts arrive at the same time: one succeeds.
7. No two users have the same email, also when two registrations arrive at the same time: one succeeds. Capital
   letters make no difference.
8. The age is kept as it was given: it does not go up as time passes.
9. A new user gets the service's default credit limit, $1,500.00. The limit is set in the service's configuration,
   and changing it does not change the users already registered.
10. Two merchants can have the same name.

## Who can do what
| What | Who |
|------|-----|
| Register a user | Anyone, without being signed in (through the login application). |
| See a user | Only that user. An operator sees only their own data. |
| Register a merchant | An operator. |
| See a merchant | An operator. |

## What the user is told when it cannot be done
Nothing is saved in these cases. The problems come in this order, and all those of one step are told at once (registering a user
needs no sign-in and no permission, so steps 1 and 3 do not apply to it):

1. The user is not signed in.
2. What was typed cannot be read: something is missing, or the age is not a whole number.
3. The user is not allowed to do it.
4. What was typed breaks a rule: blank, too long, an age out of range, an email that is not one.
5. What is already registered: first the user number, then the email.

| When | The user is told |
|------|------------------|
| The user is not signed in, and it is needed | We could not tell who you are. Please sign in again. |
| The user is not allowed | You do not have permission to do this. |
| The user number is missing | We could not tell who you are. Please sign in again. |
| The first name or the merchant's name is missing or blank | Enter a name. |
| The first name or the merchant's name is longer than 100 characters | The name can have at most 100 characters. |
| The last name is missing or blank | Enter a last name. |
| The last name is longer than 100 characters | The last name can have at most 100 characters. |
| The first name or the merchant's name has an emoji | The name cannot contain emojis. |
| The last name has an emoji | The last name cannot contain emojis. |
| The email has an emoji | The email address cannot contain emojis. |
| The age is missing | Enter your age. |
| The age is not a whole number | The age must be a whole number. |
| The age is less than 18 | You must be at least 18 years old. |
| The age is more than 120 | Enter a valid age. |
| The email is missing or blank | Enter an email address. |
| The email is not shaped like one, or is longer than 254 characters | Enter a valid email address. |
| The user number is already registered | You are already registered. |
| Another user has that email | That email address is already registered. |
| The user asks for their own data but is not registered | We could not find that user. |
| No merchant has that number (asked by an operator) | We could not find that merchant. |

Someone who asks for another user's data is told they are not allowed, whether that user exists or not.

## Out of scope
* Signing in and passwords, profiles, addresses, identity checks.
* Updating or deleting users and merchants, listing them.
* Operators seeing other users' data (`specs/TODO.md`).
* Merchants registering themselves or being users, and what a merchant does when it calls the service (checkout and
  refunds, later features).
* Changing a user's credit limit, and using it (credit decision, later).
* The screens (the webapp project).

## Examples
In these examples today is December 16, 2026 (UTC), user 1 is an operator, users 20, 30 and 40 are not, and each
example starts from what the previous ones registered.

### 1. A user is registered
User 20 is registered with first name Ana, last name García, age 30 and email ana@example.com, and gets:

| Number | First name | Last name | Age | Email | Credit limit | Registered |
|--------|------|---------|-----|-------|--------------|------------|
| 20 | Ana | García | 30 | ana@example.com | $1,500.00 | 2026-12-16 |

### 2. Ages
| User 30 is registered with age | The user is told |
|----------------------------|------------------|
| 17 | You must be at least 18 years old. |
| empty | Enter your age. |
| "thirty" | The age must be a whole number. |
| 18.5 | The age must be a whole number. |
| 121 | Enter a valid age. |
| 18 or 120 (and the rest valid) | Registered. |

### 3. Several problems at once
User 40 is registered with a blank first name, no last name, age 16 and email "ana", and is told only what is missing:

* Enter a last name.

With the last name added, they are told:

* Enter a name.
* You must be at least 18 years old.
* Enter a valid email address.

### 4. Already registered
| Who is registered, and with what | The user is told |
|------------------------------|------------------|
| User 20 again, with another email | You are already registered. |
| User 20 again, with the same data | You are already registered. |
| User 40, with first name "Ana 😀" | The name cannot contain emojis. |
| User 40, with ana😀@example.com | The email address cannot contain emojis. |
| User 40, with ANA@Example.com | That email address is already registered. |
| Users 40 and 50 at the same time, with the same new email | One is registered; the other is told the email is already registered. |

### 5. An operator is a user, not a customer
User 1 is registered with their own data and can see it. User 1 asking for user 20 is told: You do not have permission
to do this.

### 6. Seeing a user
| Who asks | For user | Result |
|----------|--------------|--------|
| User 20 | 20 | The data of example 1. |
| User 30 | 20 | You do not have permission to do this. |
| User 30 | 99 | You do not have permission to do this. |
| User 40 (not registered) | 40 | We could not find that user. |
| Nobody signed in | 20 | We could not tell who you are. Please sign in again. |

### 7. Merchants
Operator 1 registers "Book Store" and then another "Book Store". Both are registered, each with its own number:

| Number | Name | Registered |
|--------|------|------------|
| 1 | Book Store | 2026-12-16 |
| 2 | Book Store | 2026-12-16 |

| Who asks | What | Result |
|----------|------|--------|
| Operator 1 | See merchant 1 | Its data. |
| Operator 1 | See merchant 99 | We could not find that merchant. |
| Operator 1 | Register a merchant with a blank name | Enter a name. |
| User 20 | See merchant 1 | You do not have permission to do this. |
| User 20 | Register a merchant | You do not have permission to do this. |
| User 20 | Register a merchant with no name | Enter a name. |
