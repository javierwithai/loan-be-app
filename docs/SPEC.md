I want to create a todo app.

This application is going to manage tasks users want to remember about. The main properties are

* A user can register. 
  * Name and surname are both required (cannot be empty).
  * Name + surname must be unique. Registering a second user with the same name and surname is refused.
  * The app assigns the user's id.

* A user has the following properties.
  * id: Long
  * name: String
  * surname: String

* Every operation is done on behalf of a user (the acting user). If that user does not exist, the operation is refused.

* A task can be created.
  * Title and description are both required (cannot be empty).
  * The app assigns the task's id.
  * A new task always starts as PENDING.
  * The task belongs to the user that created it.
  
* A task has at least the following properties
  * id: Long 
  * title: String
  * description: String
  * state: State
    * This is going to be an enumeration that in the future we may extend. Current values are PENDING, COMPLETED.
  * user: User. User that created that task.
  * creationDate: date in UTC
    * The exact moment (date and time) the task was created. Set automatically by the app; it cannot be changed.
  * completionDate: date in UTC
    * The exact moment (date and time) the task was marked as COMPLETED. Set automatically by the app.
    * Empty while the task is PENDING.

* A task can be retrieved. Meaning, I want to be able to get a task by its ids and I get back the object associated with 
  that task if it exists. Only the user associated with the task can retrieve it; for anyone else it behaves as if the
  task does not exist.

* Tasks can be listed. Given a user id, we can retrieve all tasks that user has associated with its user id.
  * Only the user themselves can list their tasks.
  * The list includes every task (PENDING and COMPLETED), ordered by creationDate (oldest first).

* A task can be marked as completed. Given a task id, it transitions from PENDING to COMPLETED. Only the user associated
  with the task can change its state.
  * Completing a task sets its completionDate to the current moment.
  * Completing a task that is already COMPLETED does nothing and is not an error. Its original completionDate is kept.
  * A COMPLETED task cannot go back to PENDING.

* Tasks and users have to be saved durably. Meaning, when the app is shutdown for any reason, those tasks and users that
  have been modified successfully (created, updated or any future new operations) have to preserve those modifications
  when the app starts again.

## Out of scope for the first version

* Editing a task's title or description.
* Deleting tasks.
* Reopening a COMPLETED task.
* Filtering or sorting the task list.
