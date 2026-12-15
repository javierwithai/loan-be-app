Ticket state: NOT_STARTED

# LOAN_APP-5: Error messages a user can read

Type: technical work, backend ticket.

## What it does
Error messages were written for developers: they use API names (`minAmount`) and API units (3600 basis points), and
`INVALID` does not say which rule failed, so a screen cannot reword an error without repeating the rule. After this
ticket every error carries a sentence a screen can show as it is, a code that names the rule, and the rule's limits.

## Requirements

### The entries of `errors`
1. Each entry keeps `field` (the name the client sent) and has:
   * `code`: names the kind of rule that failed;
   * `params`: the rule's limits, in API units (basis points, cents). Left out when the rule has none;
   * `message`: a sentence that can be shown to a user as it is.
2. A `message` uses what a person calls things, never API names, and the units a person uses: percentages for the rate
   and dollars for money (`$5,000.00`).

   | Field | Called |
   |-------|--------|
   | `code` | plan code |
   | `name` | plan name |
   | `installments` | number of installments |
   | `frequency` | payment frequency |
   | `aprBasisPoints` | interest rate |
   | `minAmount` | minimum purchase |
   | `maxAmount` | maximum purchase |
   | `amount` | purchase amount |
   | `status` | plan status |

3. The rules of the values of a plan:

   | Field | `code` | `params` | `message` |
   |-------|--------|----------|-----------|
   | `code` | `INVALID_FORMAT` | | The plan code must start with a capital letter and use only capital letters, digits and _. |
   | `code` | `TOO_LONG` | `max: 40` | The plan code can have at most 40 characters. |
   | `name` | `BLANK` | | Enter the plan name. |
   | `name` | `TOO_LONG` | `max: 100` | The plan name can have at most 100 characters. |
   | `installments` | `OUT_OF_RANGE` | `min: 1, max: 60` | The number of installments must be between 1 and 60. |
   | `aprBasisPoints` | `OUT_OF_RANGE` | `min: 0, max: 3600` | The interest rate must be between 0% and 36%. |
   | `minAmount` | `NOT_GREATER_THAN` | `limit: 0` | The minimum purchase must be greater than $0.00. |
   | `maxAmount` | `NOT_GREATER_THAN_FIELD` | `field: minAmount` | The maximum purchase must be greater than the minimum purchase. |
   | `amount` | `NOT_GREATER_THAN` | `limit: 0` | The purchase amount must be greater than $0.00. |

4. Requests that cannot be read:

   | When | `code` | `params` | `message` |
   |------|--------|----------|-----------|
   | A field is missing | `REQUIRED` | | Enter the interest rate. (With the field's name from requirement 2.) |
   | A number is expected | `NOT_A_NUMBER` | | The interest rate must be a number. |
   | A value of another wrong type, or unknown | `INVALID` | | Choose a valid payment frequency. |
   | `status` of the list is not `ACTIVE` or `ALL` | `NOT_ALLOWED` | `allowed: [ACTIVE, ALL]` | Choose a valid plan status. |
   | `status` of a retire is not `RETIRED` | `NOT_ALLOWED` | `allowed: [RETIRED]` | Choose a valid plan status. |
   | The user header is missing or not a number | `REQUIRED` / `NOT_A_NUMBER` | | We could not tell who you are. Please sign in again. |
   | The body is missing or is not JSON | `REQUIRED` / `MALFORMED` | | We could not read your request. Please try again. |

### The other errors
5. `code` of the whole error does not change. `detail` becomes a sentence a user can read:

   | `code` | `detail` |
   |--------|----------|
   | `VALIDATION_FAILED` | Please correct 1 field. / Please correct 2 fields. |
   | `FORBIDDEN` | You do not have permission to do this. |
   | `PLAN_NOT_FOUND` | We could not find that payment plan. |
   | `PLAN_CODE_ALREADY_EXISTS` | There is already a plan with the code PAY_IN_4. Choose another code. |
   | `PLAN_ALREADY_RETIRED` | This plan is already retired. |
   | `INTERNAL_ERROR` | Something went wrong on our side. Please try again. |

### For later features
6. The API documentation lists the codes of `errors` and their `params`.
7. `docs/ARCHITECTURE.md` (ERRORS) says that `message` and `detail` are written for users, that a new rule gets a code
   that names it and its limits in `params`, and that clients may show the text but must decide by the `code`.

## Compatibility
The values of `code` in `errors` change (most `INVALID` become more specific). The webapp is the only client and changes
at the same time, so there is no `/v2`.

## Out of scope
* Other languages. The webapp can translate from `code` and `params`.
* Errors Spring answers itself, with no `code` (unknown path, wrong method, unsupported content type).
* Changes in the webapp.

## Examples
To be generated once the rest of this spec is agreed.
