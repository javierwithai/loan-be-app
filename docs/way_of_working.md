BRANCHES
* We work with feature branches from main.
* The idea is to keep them short-lived.
* When we finish a feature, we merge back those branches to main using a merge commit (no squash), so that the commit
  messages, and the reasons in them, are kept.
* Branch names must be like
  <keyword>-<number>_<short-description>
  For example: TODO-12_add-due-date
  * Branch names cannot contain spaces.
  * <keyword> is given in the file docs/project_name.md. If it is not provided, ask for it before doing anything.
  * <number> will be per feature. It will be given in the spec of the feature. Before implementing anything, check
    that it is present. If it is not, stop and ask for it.

COMMITS
* The subject of the commit message must be like
  [<keyword>-<number>] <Short description>
  For example: [TODO-12] Add due date
  * Use the imperative mood ("Add", not "Added").
  * Keep it short (around 50 characters at most).
* The body of the commit message has to include the reason (why) we do things. Listing which things we do without a
  why is not really necessary. For that, we already have `git show <commit>`.

DEFINITION OF DONE
Before merging a feature branch into main:
* All the tests we already had in place pass.
* New tests that test the feature have been added (see the TESTS section in docs/architecture.md).
* Docs are updated if any decision changed.

HOW WE COLLABORATE
* We build the app incrementally, little by little.
* No code is written until it is explicitly requested.
* When a document is reviewed, suggestions are discussed one at a time. Then, a summary is made. Only after the
  summary is approved, the results are written back to the document, keeping the original wording where possible.
  * In reviews, functional topics (spec.md) and technical topics (stack.md, architecture.md) are kept separate.
* When a decision is stated directly (not as a review of suggestions), it is written straight into the docs, without
  the review cycle. Any choice that had to be made while writing it (e.g. where something goes) and any contradiction
  with the existing text are pointed out instead of being resolved silently.
* Agreed decisions are recorded in the docs folder.
