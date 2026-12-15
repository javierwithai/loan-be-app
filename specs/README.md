# Tickets

One folder per ticket (a feature or technical work), named exactly like its branch:
`<keyword>-<number>_<short-description>`, e.g. `TODO_APP-12_add-due-date/`. Each folder contains:

| File | Content |
|------|---------|
| `1_spec.md` | What the module does seen from its user as a black box: the relationship between inputs, outputs and state. Its requirements, what is out of scope, and examples (concrete inputs and the expected outputs). Nothing technical: no endpoints, statuses, field or error names. In the examples, enumerations are bullet lists, or tables when their elements have parts. |
| `2_design.md` | How the spec is reached and built. At least two clear sections: MODELS (the models or additions to them, and any object, written as objects in a small pseudo-language: `object A`, then `- b: String` for each field) and API (exactly how the outside world communicates with it: for HTTP, the ENDPOINT with its body and headers, and a table of OUT answers with status, name and when). Then the ports, authorization, logging and API documentation as needed. Agreed before any code is written. |
| `3_tasks.md` | The numbered tasks to implement it, done one at a time and in order. One line per task, with details only where something is not obvious. Each starts with its state: `[]1.` not started, `[IN PROGRESS]1.` in progress, `[x]1.` finished. |

The rules are in `docs/WAY_OF_WORKING.md` (TICKETS).
