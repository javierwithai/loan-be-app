# Important notes

Decisions about the business that every ticket has to know, and that belong neither to one ticket's spec nor to the
technical docs in `docs/`. When one changes, it is changed here, in the same change that changes the code.

## Users, customers and operators
* We handle **users**: people with an account on the platform. The account, its password and its sign-in are in a
  separate **login application**, which assigns each user's id. This service never gets a password.
* A **customer** is, for the time being, a user who is not an operator. There is no model of its own.
* An **operator** is a user of our own team: the ids in `app.authorization.operator-ids`. The login application must not
  give an ordinary user one of those ids.
* A user's own data is for that user alone. Being an operator gives no access to other users' data (`specs/TODO.md`).

## Registering a user
* The login application registers a user here, with the id it assigned, once the user has an account
  (`POST /v1/users`). It is the one operation with no authorization, because nobody is signed in yet.
* So **it must be reachable only by the login application**, through the network or the gateway: whoever can call it can
  register any id, an operator's included.
* A new user gets the default credit limit ($1,500.00, `app.users.default-credit-limit`). Changing it does not change
  the users already registered.

## Merchants
* A merchant is a business that sells to customers. It is **not a user**: it never signs in or borrows.
* Merchants cannot register themselves: an operator registers them, and only operators can read them.
