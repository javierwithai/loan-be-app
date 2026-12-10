How the webapp's tests are written. The webapp is a separate project in webapp/. The backend's tests are in
docs/TESTING.md.

* The webapp has its own unit tests and its own end-to-end tests.
* Unit tests mock their dependencies (e.g. the calls to the backend's API), in the spirit of Mockito in the backend.
  * We prefer mocks that do not need an external server.
