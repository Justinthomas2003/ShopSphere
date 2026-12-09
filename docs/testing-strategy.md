# Testing Strategy

From `backend`, run `mvn test` for the Spring context, service, security and workflow tests. The PostgreSQL-only integrity/concurrency tests need a configured PostgreSQL profile and database; they do not run against default H2. From `frontend`, run `npm ci`, `npm test`, and `npm run build`. Verify API workflows with Swagger UI or the Postman collection; set demo login variables in a local Postman environment. Record the commands, environment/profile, pass/fail counts, and any skipped database-specific tests when preparing a submission.
