# AGENTS.md

Backend service for a Loan APP (Kotlin, Spring Boot, MySQL).

The docs in `docs/` are the single source of truth. This file only tells you
what to read and when. Do not duplicate their content here.

## Before doing anything
1. Read `docs/WAY_OF_WORKING.md` and follow it. In particular:
   - We work incrementally. Do not write code until it is explicitly requested.
   - Reviews: discuss suggestions one at a time, then summarize, and only write
     to the docs after the summary is approved.
2. Check `PROJECT_ID` in `.env`: the keyword used in branch names and commit subjects.
   If it is missing, ask for it before doing anything.
3. Read `docs/CODE_QUALITY.md` and follow it. Above everything else, its GOLDEN
   RULE: never change an existing test without asking for permission first.

## Before implementing a ticket
- Find the ticket's folder in `specs/` (named like its branch, with its number):
  `1_spec.md`, `2_design.md` and `3_tasks.md`. If it is missing or has no number, stop
  and ask for it. Follow `3_tasks.md` one task at a time, keeping each task's state
  mark up to date ([], [IN PROGRESS], [x]).
- Read the docs relevant to the task:
  - `docs/STACK.md`: technologies and tools.
  - `docs/ARCHITECTURE.md`: package structure, layering, dependency rules,
    authorization, routes and documentation rules. Read it before writing any
    code.
  - `docs/TESTING.md`: how tests are written. Read it before writing any code
    or tests.
  - For a webapp ticket (`webapp/`): the docs in `docs/webapp/` instead of
    `docs/STACK.md`, `docs/ARCHITECTURE.md` and `docs/TESTING.md`.
- How to build, run and test the project: `README.md`.

## About template_init_spec/
- `template_init_spec/init_plan.md` is the record of how this project's template
  was built, step by step. It is not where new work goes: every new piece of
  work, a feature or technical, is a ticket in `specs/` (docs/WAY_OF_WORKING.md).

## When a decision changes
Record it in the matching doc in `docs/`, keeping the existing wording where
possible. Do not record decisions only in this file.
