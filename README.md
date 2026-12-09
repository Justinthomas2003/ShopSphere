# ShopSphere

ShopSphere is a full-stack Amazon-inspired e-commerce portfolio application.

> Development status: a Compose build and startup completed on December 9, 2026; the submitted terminal output reported PostgreSQL and backend healthy and the frontend started. Runtime screenshots are in [docs/screenshots](docs/screenshots/README.md). See [the testing strategy](docs/testing-strategy.md) for verification commands.

## Implemented

- Spring Boot 4.0.0 backend on Java 25
- React 19 + TypeScript + Vite frontend
- H2 development database by default; PostgreSQL-ready configuration
- 8 categories, 8 brands, 24 seeded products on an empty database, 3 customers, and 1 admin
- Paginated product and category APIs
- BCrypt password hashing
- JWT login and registration
- Role-based Spring Security configuration
- JPA-backed carts and stock validation
- Order creation, cancellation and status transitions
- Simulated payment initiation and status processing
- Low-stock and sales administration reports
- Search/filter/sort product queries
- Centralized validation and API error responses
- Product create/update validation for required names, positive prices, and non-negative stock
- Responsive storefront with product search, category/price/stock filters, sorting, and pagination
- Session-aware login/registration/logout and role-protected customer/admin routes
- Cart quantity updates/removal, checkout with simulated payments, order history/details, and eligible-order cancellation
- Admin dashboard, reports, and product/category/customer/order management screens
- Frontend authentication and route-protection tests
- Swagger/OpenAPI dependency
- Docker and Docker Compose definitions

## Development accounts

The development seeder provisions customer and administrator accounts. Supply the local account email and password directly in your local Postman environment; do not commit real credentials.

## Run locally

Backend:

```powershell
cd backend
mvn spring-boot:run
```

Frontend:

```powershell
cd frontend
npm ci
npm run dev
```

Open `http://127.0.0.1:5173` for the Vite development server. With Compose, use `http://127.0.0.1:15173`.

The default backend profile uses an in-memory H2 database for development. It is not evidence of PostgreSQL behavior or durable storage.

Useful endpoints:

- Local backend health: `http://localhost:8080/actuator/health`
- Local Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- Compose backend health: `http://localhost:18080/actuator/health`
- Compose Swagger UI: `http://localhost:18080/swagger-ui/index.html`
- Compose products: `http://localhost:18080/api/v1/products`
- Compose categories: `http://localhost:18080/api/v1/categories`

## Screenshots

Runtime screenshots of the [storefront](docs/screenshots/storefront.png), [sign-in page](docs/screenshots/login.png), [shopping cart](docs/screenshots/cart.png), [Swagger UI](docs/screenshots/swagger-ui.png), and [administrator dashboard](docs/screenshots/admin-dashboard.png) are in [docs/screenshots](docs/screenshots/README.md).

## PostgreSQL local development

The PostgreSQL profile expects database `shopsphere` and user `shopsphere` by default. `DB_PASSWORD` is required; supply the valid password for that local database user in your own PowerShell session. Do not send or commit it. PostgreSQL 18.6 was verified locally: Flyway V1 and V2 applied, Hibernate schema validation passed, and the local integrity checks passed. The separate Docker Compose database runs PostgreSQL 17.12 and passed its Flyway and product-integrity checks. Compose named-volume persistence was verified by restarting only its PostgreSQL container. Test records are retained. The prior unreferenced invalid test row in the local database was recorded and removed after checking its references; no credentials were exposed.

```powershell
$env:SPRING_PROFILES_ACTIVE = "postgres"
$env:DB_URL = "jdbc:postgresql://localhost:5432/shopsphere"
$env:DB_USERNAME = "shopsphere"
$env:DB_PASSWORD = [Environment]::GetEnvironmentVariable("DB_PASSWORD", "User")
if (-not $env:DB_PASSWORD) { throw "Set DB_PASSWORD in your local user environment first." }
$env:JWT_SECRET = "<a-random-secret-at-least-32-characters>"
cd backend
mvn spring-boot:run
```

The `postgres` profile enables Flyway and Hibernate schema validation (`ddl-auto=validate`). Flyway migrations run on application startup. The generated local application password is stored at Windows User scope; do not print, share, or commit it. Never use example values in a shared or production environment.

## Docker Compose

Docker Desktop, Docker Engine, Docker CLI, and Compose are available and were verified on Windows (Docker 29.10.1, Compose v5.8.1, `desktop-linux` context). The Compose database runs `postgres:17-alpine` / PostgreSQL 17.12 and publishes host port 15433 to avoid collisions with local or other Compose databases. The backend connects over the internal `postgres:5432` service network. Compose publishes the backend on 18080 and frontend on 15173 to avoid collisions with other local projects. Its unique `shopsphere_app_pg` named volume keeps ShopSphere data separate from other projects.

### Install and start Docker Desktop on Windows

Install Docker Desktop from the [official Windows instructions](https://docs.docker.com/desktop/setup/install/windows-install/). If `winget` is available, the package can be installed from PowerShell with:

```powershell
winget install --exact --id Docker.DockerDesktop
```

Start Docker Desktop from the Windows Start menu and wait until it reports that the Engine is running. The Compose file uses Linux containers; WSL 2 is the usual backend. Check/update WSL if Docker Desktop requests it, then restart Windows if prompted:

```powershell
wsl --status
wsl --update
```

Verify the client, Engine, and Compose plugin before continuing:

```powershell
docker version
docker info
docker compose version
```

### Start ShopSphere

If `.env` does not already exist, copy the example environment file, replace all local placeholders with unique values, and keep `.env` out of source control. Avoid overwriting an existing local `.env`. The expected local database/user defaults are `shopsphere`; `POSTGRES_PASSWORD` is mapped to the backend's required `DB_PASSWORD`.

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
# Edit .env locally; do not share or commit it.
docker compose config
docker compose up -d --build
docker compose ps
docker compose logs --tail=100
```

Services are exposed at `http://localhost:15173` (frontend), `http://localhost:18080` (backend), and `localhost:15433` (PostgreSQL from the host). The database data is stored in the `shopsphere_app_pg` named volume. To stop the services without deleting data:

```powershell
docker compose down
```

`docker compose down -v` deletes the database volume and all data in it.

To check Flyway and volume persistence, inspect the migration history and restart only PostgreSQL. The final audit verified that the `Postman Product` marker, product count, and Flyway V1/V2 history remained unchanged:

```powershell
docker compose exec postgres psql -U shopsphere -d shopsphere -c "select version, success from flyway_schema_history order by installed_rank"
docker compose restart postgres
docker compose ps
```

Do not use `docker compose down -v`, `docker volume rm`, or Docker prune commands for persistence checks; they remove data.

## Tests

```powershell
cd backend
mvn test
cd ..\frontend
npm test
npm run build
```

Latest recorded verification is in [docs/verification-results.md](docs/verification-results.md): Maven 21 tests (0 failures, 0 errors, 1 PostgreSQL-only skip under H2), frontend 8 tests, production build success, and Newman 28 requests/60 assertions with 0 failures against the isolated Compose stack. PostgreSQL 17.12 started healthy and applied Flyway V1–V4.

To run the PostgreSQL inventory concurrency test against the separate local PostgreSQL instance, first configure the PostgreSQL profile and `DB_PASSWORD` as shown above, then run:

```powershell
cd backend
mvn -Dtest=InventoryConcurrencyTests test
```

Import `postman/ShopSphere.postman_collection.json` into Postman. Set the customer/admin login variables in a local Postman environment before running authenticated requests. Swagger/OpenAPI is available at the URLs above.

## Verification status

The December 9, 2026 verification run built and started the isolated ShopSphere Compose stack; PostgreSQL and backend were healthy and the frontend was running. The project includes backend tests, frontend tests/build scripts, a Postman collection, and Swagger/OpenAPI. See [docs/verification-results.md](docs/verification-results.md) for results and [docs/testing-strategy.md](docs/testing-strategy.md) for repeatable commands.

## Developer Arena analysis

1. **How does Spring Boot simplify enterprise application development?** It provides opinionated dependency configuration, embedded application servers, production monitoring, externalized configuration and starter dependencies, allowing teams to focus on business code instead of framework assembly.
2. **What are the benefits of Spring Data JPA over plain JDBC?** JPA provides entity mappings, repositories, derived queries, transaction integration and database portability. It reduces repetitive SQL while still allowing native or custom queries for performance-sensitive operations.
3. **How does dependency injection improve testability?** Constructor injection makes collaborators explicit, enables isolated Mockito unit tests and allows implementations or test doubles to be supplied without constructing application objects manually.
4. **What security considerations are crucial for e-commerce?** Enforce authentication and authorization for every resource, hash passwords, rotate or revoke credentials safely, validate ownership, protect secrets and CORS settings, prevent injection and overselling, and never store real card CVV or credential data.
5. **How can API performance be optimized?** Use pagination, indexes, selective DTO projections, transaction boundaries and fetch strategies that avoid N+1 queries. Cache appropriate read-only data, compress responses and measure slow queries before scaling infrastructure.
