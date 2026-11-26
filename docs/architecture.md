* I want my app to have an hexagonal architecture.

APP STRUCTURE
* root (it doesn't have to be called "root". It will just the top level package)
  * controller
    * dto
  * domain
    * model
    * exception
    * services
      within this package goes the services definition.
      * inports (interface definition)
      * outports (interface definition)
  * configuration
  * repository
    * repository A
      * dto
      * adapter
  * shared

CONTROLLERS
* They are the bridge with the outside world.
* They receive the incoming request, validate it, convert to a model. Then, they receive the output from the service,
  create an HTTP response and send it.
* dto inside controller allow us to read what is coming from the outside.

DOMAIN
  MODELS
  * They represent the entities of our app. They are completely decoupled of any kind of Framework. Only language level
  constructs and annotations are allowed here.
  
  SERVICES
  * Services are at the core of that architecture and they implement the business logic of the app. No other component
    can implement the business logic.
  * They have IN port and OUT ports.
    * IN ports defines the interface they provide to be used.
    * OUT ports defines the interface the dependencies must fulfill in order to be used.
    * Both ports will have just one input parameter object and one output object that will hold all the necessary data. These objects (in and out objects can be defined in the very same interface that defines the port).
    * Objects coming to services, via IN ports or via OUT ports, must be models. Meaning, it is the responsibility of 
      those ports to convert their objects to models.
  * Services can use other services via their interfaces. In this particular scenario, it is not necessary to create an 
    OUT port to use that service from another service. We just use the IN port interface.

CONFIGURATION
* Configuration classes are the way we create component or services and compose them when it is not possible to be 
  done via annotations.

REPOSITORY
* They access the database or external services.
* For each of the repositories, we put it in its own directory. Also, if it needs prepare output data to be sent, via parameters, body or headers, we favor creating DTOs for those things via separate components. Those components are the adapters.

SHARED
* Any other component that is not business logic, doesn't fit in any of the other concepts and can be used from all the other places.

DEPENDENCIES
* We favor composition of objects via injection of dependencies using the Spring framework.
* Creation of services or functional components should be done in configuration files.
* Configuration of components should be done via the application properties files.
* The app has to be testable. Meaning, avoid placing in services or components indeterministic components that cannot
  be replaced at test time. For example, instead of 
    ```
    LocalDateTime.now()
    ```
  in the middle of a function, that component should have a dependency to get the current date and time. Then, in tests, 
  that component can be changed by a component that retrieves a fixed date.

TESTS
* All the tests have to be independent of one another so that the way they are run does not interfere with the results.
  We want to be able to run them in parallel.

* Every functionality we implement has to
  * pass all the tests we already had in place.
  * failing tests cannot be modified under no circumstance.
  * adds new tests that test the functionality we are currently implementing.

* We favor unit tests where we test components or services in isolation. Meaning
  * we inject mocks of their dependencies.
  * then, globally or for each test, we change the behavior of those dependencies to return exactly what we want.
  * then, we check that what we expect is what we got.

* For repositories, we have to do tests with TestContainers instead of unit tests. Meaning, we have to start a 
  MySQL container and use the actual MySQL for the tests. We have to go through and test all the possible important
  situations. 
  * For example, when you get all the tasks from the database given a user id some of the things that cannot be missing
    * database is empty
    * database is not empty, but the user has not tasks.
    * the user has tasks, but only 1 and no other user has tasks.
    * the user has tasks, but only 1 and other users have tasks.
    * the user has more than 2 tasks but no other user has.
    * the user has more than 2 tasks but other users have as well.

REUSABILITY
* We favor code that can be reusable. Favor generality and parameterization over copy/paste with different values.