I want to create a todo app.

This application is going to manage tasks users want to remember about. The main properties are

* A task can be created.
  
* A task has at least the following properties
  * id: Long 
  * title: String
  * description: String
  * state: State
    * This is going to be an enumeration that in the future we may extend. Current values are PENDING, COMPLETED.
  * user: User. User that created that task.

* A user has the following properties.
  * id: Long
  * name: String
  * surname: String
    
    
* A task can be retrieved. Meaning, I want to be able to get a task by its ids and I get back the object associated with 
  that task if it exists.

* Tasks can be listed. Given a user id, we can retrieve all tasks that user has associated with its user id.

* A task can be marked as completed. Given a task id, it transitions from PENDING to COMPLETED. Only the user associated
  with the task can change its state.

* Tasks have to be saved durably. Meaning, when the app is shutdown for any reason, those tasks that have been modified
  successfully (created, updated or any future new operations) have to preserve those modifications when the app starts
  again.