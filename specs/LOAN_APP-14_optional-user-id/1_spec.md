Ticket state: IN_PROGRESS

# LOAN_APP-14: Optional user number

Type: feature, backend ticket. It changes the registration of a user (`specs/LOAN_APP-7_customers-and-merchants`).

## What it does
Until now, whoever registers a user has to say which number the user gets. From now on the number is optional:
* With a number, the user is registered with it, as before.
* Without one, the service gives the user the next free number.

## Inputs
* The same as when registering a user (`LOAN_APP-7`), except that the user number may be left out.

## Outputs
* The user as registered, with its number, whether it was given or assigned.
* The same refusals as before. A user number given that is already registered is refused as before. A user without
  a number can never be refused for its number.

## State
* The service remembers the users, as before.
* The numbers the service assigns never repeat and never take one that is in use, whether it was assigned or given.

## Requirements
1. The numbers the service assigns are always above 500. The numbers up to 500 are kept for special users, such as the
   operators, who are registered with the number they are given.
2. The number assigned is the next one after the highest number ever used (assigned or given) above 500; the first one
   is 501. It is never one already in use.
3. A number given by the caller is accepted as before, whatever its value (the ones up to 500 included). If it is above
   the highest, the next assigned number follows it.
4. Two registrations at the same time without a number get different numbers.
5. A registration that is refused (for example, for its email) may leave a gap in the numbers. A number is never reused.

## Out of scope
* Giving a number to the operators, or changing how they are listed.
* Changing the number of a user already registered.
* Making the numbers unguessable.

## Examples
### 1. No number
* No users above 500, user registered without a number: it gets 501.
* Users 501 and 502 exist, user registered without a number: it gets 503.
* Users 20 and 501 exist, user registered without a number: it gets 502.
* Only user 20 exists: a user registered without a number gets 501, not 21.

### 2. Number given
* User registered with 20: it gets 20.
* User registered with 900 (the highest was 502): it gets 900. The next one without a number gets 901.
* User registered with 20 again: You are already registered.

### 3. Without a number, but refused
* Without a number and with an email already registered: That email address is already registered. The next one without a
  number may skip the number that was not used.

### 4. At the same time
* Two users registered at the same time without a number: they get two different numbers, e.g. 504 and 505.
