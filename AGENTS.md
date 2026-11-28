# AGENTS.md

Backend service for a todo app (Java, Spring Boot, MySQL).

The docs in `docs/` are the single source of truth. This file only tells you
what to read and when. Do not duplicate their content here.

## Before doing anything
1. Read `docs/WAY_OF_WORKING.md` and follow it. In particular:
   - We work incrementally. Do not write code until it is explicitly requested.
   - Reviews: discuss suggestions one at a time, then summarize, and only write
     to the docs after the summary is approved.
2. Check `docs/PROJECT_NAME.md` for the keyword used in branch names and commit
   subjects. If it is missing, ask for it before doing anything.
3. Read `docs/CODE_QUALITY.md` and follow it. Above everything else, its GOLDEN
   RULE: never change an existing test without asking for permission first.

## Before implementing a feature
- Check that the feature's spec includes its number. If it does not, stop and
  ask for it.
- Read the docs relevant to the task:
  - `docs/SPEC.md`: what the app does (functionality).
  - `docs/STACK.md`: technologies and tools.
  - `docs/ARCHITECTURE.md`: package structure, layering, dependency rules,
    authorization, routes, documentation and testing rules. Read it before
    writing any code.
- How to build, run and test the project: `README.md`.

## Before continuing planned technical work
- `dev_specs/` holds the plans for technical work that is not a feature, e.g.
  `dev_specs/init_plan.md` (the project skeleton, done step by step). Check the
  plan and its next step before continuing that work.

## When a decision changes
Record it in the matching doc in `docs/`, keeping the existing wording where
possible. Do not record decisions only in this file.
