/**
 * Controllers: the bridge with the outside world. They receive the request, validate it (validator), convert it
 * to a model (adapter), call the service through its IN port, and turn the result into an HTTP response. A single
 * @RestControllerAdvice here maps exceptions to HTTP responses. OpenAPI annotations are only allowed in this
 * package.
 */
package com.javiermediavillavegas.todoapp.controller;
