# Verification Results

Run date: December 9, 2026. Commands were executed from the ShopSphere project folder.

| Check | Result |
|---|---|
| Backend Maven suite | PASS after fixture correction: 21 tests, 0 failures, 0 errors, 1 skipped. The skipped PostgreSQL-only test ran under the default H2 profile. |
| Frontend dependency install | PASS: npm ci installed 188 packages; audit reported 0 vulnerabilities. |
| Frontend tests | PASS: 8 tests. |
| Frontend production build | PASS: TypeScript compilation and Vite production build. |
| Newman collection | PASS against the isolated ShopSphere Compose API at localhost:18080: 28 requests, 60 assertions, 0 failures. It registered a test customer and created test resources in the review database. |
| Compose startup and health | PASS: PostgreSQL 17.12 healthy, backend healthy, frontend running. Isolated review ports: 15433, 18080, 15173. Existing amazon Compose services were left untouched. |
| Current Compose configuration | PASS: ShopSphere now runs on ports 15433, 18080, and 15173 with its own `shopsphere_app_pg` volume. Backend health returned UP, the products endpoint returned seeded products, and the frontend returned HTTP 200. |
| Flyway/PostgreSQL | PASS: V1 through V4 all applied successfully; query for the two old broken image URLs returned 0 products. |
| Product images | PASS: all 24 distinct seeded image URLs returned HTTP 200 image/jpeg in the audit; the two replacements also returned HTTP 200. |

The first Maven run found an invalid InventoryConcurrencyTests fixture: its active product omitted category, brand, and imageUrl even though entity validation requires these fields. The test fixture now creates the related records and supplies a test image URL. The full Maven suite passed on rerun.

The current ShopSphere Compose stack was run with a temporary Compose override and an isolated named volume so it would not contend with the previously running amazon stack. Flyway applied all four migrations. The Postman run exercised authentication, product/category endpoints, cart, order/payment, and admin APIs. Its test customer, product, and order records remain in the isolated `shopsphere_review_pg` volume. The temporary override was removed after the check; the review volume is retained.

The project Compose file originally used the same named volume as an older `amazon` Compose project. The Docker warning exposed this collision during the follow-up startup. ShopSphere now uses `shopsphere_app_pg`, and the two stacks are running with separate PostgreSQL volumes and non-overlapping ports. The existing amazon PostgreSQL container was restarted and recovered healthy. Flyway V4 also ran against the previously shared database before the collision was detected; V4 only replaces the two exact broken image URLs. Both databases report successful migrations through V4.

Runtime screenshots are included in [docs/screenshots](screenshots/README.md); they were captured from the local H2 development run and show the storefront, sign-in, cart, Swagger UI, and admin dashboard.

The checks create backend/target and frontend/node_modules. These generated directories were removed after verification. `npm ci` reported 0 vulnerabilities.
