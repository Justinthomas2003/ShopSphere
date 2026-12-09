# Database Schema

PostgreSQL is the persistent Docker database. The default development/test profile uses H2. Flyway SQL migrations define the PostgreSQL schema; Hibernate validates it on startup. Monetary amounts use NUMERIC(12,2) and Java BigDecimal. Product stock uses an optimistic version column.

## Entity relationship overview

~~~mermaid
erDiagram
  USERS ||--o{ USER_ROLES : has
  USERS ||--o| CARTS : owns
  CARTS ||--o{ CART_ITEMS : contains
  PRODUCTS ||--o{ CART_ITEMS : selected_as
  CATEGORIES ||--o{ PRODUCTS : classifies
  BRANDS ||--o{ PRODUCTS : brands
  USERS ||--o{ ORDERS : places
  ORDERS ||--|{ ORDER_ITEMS : contains
  PRODUCTS ||--o{ ORDER_ITEMS : snapshots
  ORDERS ||--o| PAYMENTS : paid_by
  PRODUCTS ||--o{ INVENTORY_TRANSACTIONS : records
~~~

## Tables and important fields

| Table | Key fields | Notes |
|---|---|---|
| users | id, name, email, password, active | Email is unique. Password stores a BCrypt hash and is never serialized. |
| user_roles | user_id, role | Element collection keyed by (user_id, role); roles include ROLE_USER and ROLE_ADMIN. |
| categories | id, name, slug, image_url | Category name is unique. |
| brands | id, name | Brand name is unique. |
| products | id, name, description, price, original_price, image_url, stock, rating, review_count, active, category_id, brand_id, version | Category/brand are nullable for inactive/legacy products. Active catalog completeness is validated in the entity. |
| carts | id, user_id | One cart per user; user_id is unique. |
| cart_items | id, cart_id, product_id, quantity | Many items per cart; each item references a product. |
| orders | id, user_id, total, status, created_at | Each order belongs to one customer. |
| order_items | id, order_id, product_id, quantity, product_name, unit_price | Stores product name and unit-price snapshots for order history. |
| payments | id, order_id, amount, status, transaction_reference, created_at | One payment row per order; transaction reference is unique and uses a SIM- prefix. |
| inventory_transactions | id, product_id, quantity_change, reason, created_at | Stock adjustments with reason and timestamp. |

## Relationships and ownership

- UserAccount has a one-to-one cart and one-to-many orders. Roles are stored in user_roles.
- Cart has many CartItems with cascade and orphan removal. Each CartItem references one Product.
- Product references one Category and one Brand; each category and brand can be referenced by many products.
- Order references one UserAccount, owns many OrderItems, and has an optional one-to-one Payment.
- OrderItem references one Product and its parent Order. It also stores productName and unitPrice snapshots.
- InventoryTransaction references one Product. Order placement and cancellation record stock deltas.
- Order/payment/customer reads enforce ownership checks. Administrative reads use ADMIN authorization.

## Constraints and indexes

V1 creates tables, foreign keys, and indexes for product category/brand/name, cart items by cart, and orders by user/status. V2 requires non-blank names, non-null stock, non-negative prices, and non-negative stock. V3 contains catalog adjustments and active-catalog checks. V4 updates the two unavailable seed image URLs without rewriting earlier migrations. JPA validation requires positive prices on incoming product requests, active product category/brand/image fields, and originalPrice greater than or equal to price.

Order placement and cancellation run transactionally. Product versioning detects concurrent stock writes. The test suite includes a last-unit concurrency test; the PostgreSQL-only integrity test requires the postgres profile and a running PostgreSQL service.

For exact DDL see backend/src/main/resources/db/migration. H2 is in-memory by default and is not durable. Compose stores data in the project-specific shopsphere_app_pg named volume.
