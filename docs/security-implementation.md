# Security Implementation

Passwords are BCrypt-hashed. Stateless JWT authentication is used. Public browsing permits product and category GET requests. Customer resources require authentication. Administrative endpoints require `ROLE_ADMIN`. CORS allows local Vite origins. JWT secrets and database credentials are environment-configurable.
