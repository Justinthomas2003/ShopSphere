# Deployment Guide

For local development, run `mvn spring-boot:run` from `backend` and `npm ci; npm run dev` from `frontend`. The backend defaults to in-memory H2; this does not verify PostgreSQL persistence.

For the full PostgreSQL-backed stack, ensure Docker Desktop is running, configure the required values in the root `.env` using `.env.example` as a template, then run from the repository root:

```powershell
docker compose up -d --build
docker compose ps
docker compose logs --tail=100
```

The frontend is at `http://localhost:15173`, the backend at `http://localhost:18080`, Swagger UI at `http://localhost:18080/swagger-ui/index.html`, and PostgreSQL is published to host port `15433`. These ports avoid conflicts with the other Compose stack using 5173, 8080, and 5433.

Stop the stack while preserving database data with:

```powershell
docker compose down
```

`docker compose down -v` also deletes the PostgreSQL named volume and its data.
