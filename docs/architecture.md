# Architecture

ShopSphere is a Spring Boot modular monolith with a React/TypeScript single-page client. The client calls the REST API over HTTP; Docker Compose runs PostgreSQL, the backend, and an Nginx frontend.

## Backend request path

~~~text
HTTP request
  -> Spring MVC controller
  -> request validation and Spring Security
  -> transactional service business rules
  -> Spring Data JPA repository
  -> PostgreSQL or H2
  -> response
~~~

Controllers are under backend/src/main/java/com/shopsphere/controller. Services contain cart pricing, order/inventory transitions, and simulated payments. Repositories encapsulate Spring Data JPA queries. Entities model persistence and relationships. DTOs define cart request/response shapes. GlobalExceptionHandler maps validation and business exceptions to ApiError responses. SecurityConfig validates stateless JWT bearer tokens and enforces public/customer/admin access.

Frontend source is under frontend/src: App.tsx defines routes/layout, auth contains the session context and tests, api.ts configures the API client, and pages contain customer/admin screens. Vite serves development on port 5173; the production frontend image serves the compiled app with Nginx on port 80.

## Database and deployment

The postgres profile enables Flyway migrations and Hibernate schema validation. H2 is the default local/test database. Compose starts PostgreSQL first, waits for its health check, then starts the backend and frontend. PostgreSQL is published on host port 15433; services use postgres:5432 internally. The frontend is published on 15173 and the backend on 18080. The Compose frontend build sets its API URL to the published backend port.

## Business transactions

Cart totals are recalculated server-side from persisted product prices. Order creation snapshots item labels and prices, checks stock, decrements inventory, records inventory transactions, creates a pending payment, and clears the cart transactionally. Cancellation restores stock and marks an existing payment refunded. Payment completion is simulated, not a real payment processor.
