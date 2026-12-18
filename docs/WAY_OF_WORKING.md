How we produce or change the code: branches, commits, order of work, refactoring. What the code looks like (anything
you can check by reading it) is in CODE_QUALITY.md.

BRANCHES
* We work with feature branches from main.
* The idea is to keep them short-lived.
* When we finish a feature, we merge back those branches to main using a merge commit (no squash), so that the commit
  messages, and the reasons in them, are kept.
  * We do it with a pull request (PR), never by merging into main locally:
    1. The agent pushes the branch and creates the PR.
    2. The developer merges it into main in GitHub, with a merge commit.
    3. We check out main and pull.
  * PR descriptions do not include the Claude session link.
* Branch names must be like
  <keyword>-<number>_<short-description>
  For example: TODO-12_add-due-date
  * Branch names cannot contain spaces.
  * <keyword> is PROJECT_ID in .env. If it is not provided, ask for it before doing anything.
  * <number> is per ticket (a feature or technical work). It is part of the ticket's folder name in specs/ (see
    TICKETS). Before implementing anything, check that the folder and its number exist. If not, stop and ask for them.

COMMITS
* The subject of the commit message must be like
  [<keyword>-<number>] <Short description>
  For example: [TODO-12] Add due date
  * Use the imperative mood ("Add", not "Added").
  * Keep it short (around 50 characters at most).
* The body of the commit message has to include the reason (why) we do things. Listing which things we do without a
  why is not really necessary. For that, we already have `git show <commit>`.
* Commit messages do not include the Claude-Session or Co-Authored-By trailers.
* Commit discipline
  * Use small, frequent commits rather than large, infrequent ones.
  * Only commit when:
    1. ALL tests are passing: the normal tests (./mvnw test) on every commit, and the end-to-end tests too (./mvnw
       verify) at the end of each use case.
    2. Test coverage is 100%, lines and branches (./mvnw test jacoco:report; see TEST CODE in TESTING.md). If it is
       not, new tests are added.
    3. The build has no warnings (they fail it).
    4. The change represents a single logical unit of work.
    5. The commit message states whether the commit contains structural or behavioral changes, with a trailer at
       the end of the body: "Change-Type: structural" or "Change-Type: behavioral". Commits that change no code
       (e.g. docs only) leave it out.
* Tidy development
  1. STRUCTURAL CHANGES: Rearranging code without changing behavior (renaming, extracting methods, moving code)
  2. BEHAVIORAL CHANGES: Adding or modifying actual functionality
  * Never mix structural and behavioral changes in the same commit.
  * Always make structural changes first when both are needed.
  * Validate structural changes do not alter behavior by running tests before and after.

REFACTORING
* Refactor only when all tests are passing.
* Use established refactoring patterns with their proper names
* Make one refactoring change at a time
* Run tests after each refactoring step
* Prioritize refactorings that remove duplication or improve clarity

DEFINITION OF DONE
Before merging a feature branch into main:
* All the tests we already had in place pass.
* The full build (./mvnw verify), end-to-end tests included, passes.
* The SonarQube quality gate passes.
* Whenever a SonarQube rule, quality gate or won't-fix decision changes (with permission), its export in sonarqube/
  is updated in the same change (./sonar export).
* New tests that test the feature have been added (see docs/TESTING.md).
* Every TODO that names the ticket is implemented. The last task checks that none is left.
* Docs are updated if any decision changed.

HOW WE COLLABORATE
* We build the app incrementally, little by little.
* No code is written until it is explicitly requested.
* When a document is reviewed, suggestions are discussed one at a time. Then, a summary is made. Only after the
  summary is approved, the results are written back to the document, keeping the original wording where possible.
  * In reviews, functional topics (the ticket's 1_spec.md) and technical topics (STACK.md, ARCHITECTURE.md) are kept
    separate.
* When a decision is stated directly (not as a review of suggestions), it is written straight into the docs, without
  the review cycle. Any choice that had to be made while writing it (e.g. where something goes) and any contradiction
  with the existing text are pointed out instead of being resolved silently.
* Agreed decisions are recorded in the docs folder.
* When a message asks the developer to make a choice, the paragraph that explains the context and asks the question
  starts with ‼️, so that it stands out among the rest of the text.
* In messages to the developer, every other paragraph starts with a square, so that what is new stands out:
  * 🟩 new information: something the developer has not seen or decided yet.
  * ⬜ no new information: a summary, or something the developer already knows.

TICKETS
* Every piece of work (a feature or technical work) is a ticket, with its own folder in specs/, named exactly like its
  branch: specs/<keyword>-<number>_<short-description>/ (e.g. specs/TODO_APP-12_add-due-date/). It contains:
  * 1_spec.md: what the module does, seen from its user (a person or another system) as a black box: the relationship
    between
    * the inputs: what the user gives,
    * the outputs: what the user gets, and what the user is told when it cannot be done,
    * the state: what the module reads, remembers or changes.
    It also has the requirements, what is out of scope, and examples (concrete inputs and the expected outputs).
    * Nothing in it is technical. How the user reaches the module is a design choice, and could be any other: so no
      endpoints, HTTP methods or statuses, names of fields or errors, codes, headers, logs or API documentation.
      Amounts, dates and sentences are written as the user sees them (e.g. $100.00, not 10000 cents).
    * The developer does not write the examples: the agent generates all the ones needed from the spec, once the rest
      of the spec is agreed. They are inputs and the outputs expected for them, with nothing technical either.
    * In the examples, what is enumerated is a bullet list. If the elements have separate parts, it is a table instead
      (e.g. the statuses a task can have: a row for each, with its name, its meaning and who can set it).
  * 2_design.md: how the spec's inputs, outputs and state are reached and built. Agreed before any code is written. It
    has at least two clear sections, MODELS and API:
    * MODELS: the models, or the additions to the existing ones, that the feature needs, drafted.
    * Models and any other object (exceptions, requests and responses, port inputs and outputs, database tables) are
      specified as objects, in a pseudo-language that is not tied to Kotlin:
      object A
        - b: String
        - c: Long?          (a ? marks what is optional)
      A short comment says what a field is when its name does not (units, computed from other fields).
      The properties that fill an object are listed one per line, never run together in a sentence or a paragraph
      (a table is the same: its columns are listed one per line, with their type and constraints in parentheses).
    * API: precisely how the communication with the outside world will be. It does not have to be HTTP. For HTTP it has
      * ENDPOINT: method and path, as in
        GET /root-path/version-path/resource-path/id-of-the-resource?params
        followed by the definition of the body, if the endpoint has one, and the headers.
      * OUT: a table of what the user gets, one row per answer, e.g.
        200 Success       You get the requested resource. Its definition.
        404 Not found     This happens when ...
        409 Illegal state This happens when ...
        The error codes and messages are not free: they follow the format of ARCHITECTURE.md (ERRORS).
    * Other sections as the feature needs: the IN and OUT ports, authorization, logging, API documentation...
  * 3_tasks.md: the numbered tasks to implement it, done one at a time and in order.
    * Each task adds a piece of code together with its tests (see ADDING NEW FUNCTIONALITY).
    * One line per task, with details only where something is not obvious.
    * Each task starts with a mark of its state, before its number:
      * []1. Add the user model -> not started
      * [IN PROGRESS]1. Add the user model -> in progress
      * [x]1. Add the user model -> finished
    * The mark is updated as the work goes: [IN PROGRESS] when the task starts, [x] when it is finished, in the same
      commit as the task's last change.
* 1_spec.md, 2_design.md and 3_tasks.md are written and agreed before the implementation starts.
* The first line of each ticket's 1_spec.md is "Ticket state: <state>", so that a search shows the state of every
  ticket. The state is one of
  * NOT_STARTED: from the creation of 1_spec.md, while the spec, design and tasks are agreed.
  * IN_PROGRESS: set when the first task in 3_tasks.md is marked [IN PROGRESS].
  * FINISHED: set in the same commit that marks the last task [x], once the DEFINITION OF DONE is met.
* State changes are committed on the ticket's branch, so main only shows them after the merge.
* template_init_spec/ is not a ticket: it is the record of how this project's template was built.

ADDING NEW FUNCTIONALITY (IMPLEMENTATION PHASE)
* Usually, new features need to add files and code in different layers of the app. We work by use case (one IN port,
  e.g. create a loan, list loans), and within each use case, layer by layer:
  * Each use case goes in its own tasks, never mixed with another use case's, and is finished through all its layers
    before the next use case starts.
  * Within a use case, we follow this order:
    * Domain
    * Repositories
    * Controller
    * End-to-end tests of the use case (see TEST DESIGN in TESTING.md)
  * The next use case starts only when the whole suite (end-to-end tests included), the verification and the gates
    pass: ./mvnw verify, SonarQube, detekt and Semgrep.
* A layer is finished when its code and its tests are written, the build with the normal tests passes and the SonarQube
  quality gate passes (./mvnw test jacoco:report sonar:sonar, with SonarQube running; end-to-end tests not included),
  and detekt and Semgrep report no findings (README.md says how to run them). Only then do we start the next one
  (the next layer of the use case, or, after its last layer, the next use case).
  A layer can have one or several commits, depending on whether its changes belong semantically to different
  commits.
  * The analysis (SonarQube, JaCoCo, detekt and Semgrep) is always run before a layer is finished. If SonarQube is
    not running, the agent starts it (./sonar up) and says so. Stopping it is left to the developer.
* When a task has to add a method to an OUT port that already has an implementation, the build cannot compile until
  the implementation has the method. The port method goes in Domain together with a placeholder implementation: it
  throws UnsupportedOperationException, carries a `// TODO(<date>, <author>) <ticket>: implemented in Repositories`
  comment, and has a test that expects the exception. Repositories replaces the placeholder with the real
  implementation and removes that test. That test exists only to be removed, so removing it needs no permission (see
  the GOLDEN RULE in CODE_QUALITY.md).
* Tests are written together with the code they test, never afterwards: a component and its tests are one step.
  We do "add X and its tests, add Y and its tests, add Z and its tests", never "add X, Y and Z, then their tests".
* Within a task, the tests come first and are approved before the implementation:
  1. Write the skeleton of the component under test, with the expected signatures and method bodies that only throw
     UnsupportedOperationException, and all the tests the task needs, taken from the ticket's 1_spec.md, 2_design.md and
     3_tasks.md.
  2. Run the tests to show that they compile and fail.
  3. The tests are reviewed, adjusted and approved. No implementation is written before the approval.
  4. Stage the approved tests (git add), so that any later change to them shows in git diff.
  5. Implement until all the tests pass and coverage is 100%, then stop: the changes are neither staged nor
     committed, so that the developer can check in the IDE's commit window that no test was changed. The code and its
     tests are committed together only when the developer says so.
* A missing case discovered while implementing gets a new test without stopping, and it is pointed out when the task
  is finished.
* Configuration is not a step of its own. It goes with the layer it serves (e.g. an HTTP repository's property class
  and client configuration in Repositories, or a configuration class that creates a service in Domain).
* End-to-end tests run at the end of each use case, after all the other checks: the full build (./mvnw verify) runs
  them last, only when everything before them passed.
  * They are a task of their own, the last of the use case. They have no skeleton or failing run: they are written, approved and then run. If
    one fails, the code is fixed.
