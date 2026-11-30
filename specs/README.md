# Tickets

One folder per ticket (a feature or technical work), named exactly like its branch:
`<keyword>-<number>_<short-description>`, e.g. `TODO_APP-12_add-due-date/`. Each folder contains:

| File | Content |
|------|---------|
| `spec.md` | What it does, its acceptance criteria, what is out of scope, and examples (concrete inputs and the expected result, e.g. a request and its response). |
| `design.md` | The models, IN and OUT ports, endpoints, errors and authorization. Agreed before any code is written. |
| `tasks.md` | The numbered tasks to implement it, done one at a time and in order. |

The rules are in `docs/WAY_OF_WORKING.md` (TICKETS).
