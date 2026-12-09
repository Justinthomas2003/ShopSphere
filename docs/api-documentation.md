# API Documentation

The canonical API prefix is /api/v1. The /api prefix is also accepted by the resource groups listed below. Swagger UI is served at /swagger-ui/index.html and the generated OpenAPI document at /v3/api-docs when the backend is running.

## Authentication and common behavior

Registration and login are public. Other endpoints require an Authorization header containing a bearer JWT, except public GET product/category endpoints and the documentation and health endpoints. ADMIN access is required for product/category writes, all /admin routes, and order status transitions.

~~~http
Authorization: Bearer <accessToken>
Content-Type: application/json
~~~

The API is stateless. Logout returns 204 but does not maintain a server-side token revocation list. Refresh is a demo stub and does not issue a refreshed token.

## Endpoint reference

| Method | Path | Access | Description |
|---|---|---|---|
| POST | /api/v1/auth/register | Public | Create a customer account |
| POST | /api/v1/auth/login | Public | Authenticate and receive a JWT |
| POST | /api/v1/auth/refresh | Public demo stub | Returns a message to log in again |
| POST | /api/v1/auth/logout | Public demo stub | Returns 204; the client discards its token |
| GET | /api/v1/auth/profile | Authenticated | Return the current account profile |
| GET | /api/v1/users/profile | Authenticated | Profile alias |
| GET | /api/v1/products | Public | Paginated active product listing |
| GET | /api/v1/products/{id} | Public | Active product details |
| GET | /api/v1/products/search | Public | Search/filter active products |
| POST | /api/v1/products | ADMIN | Create a product |
| PUT | /api/v1/products/{id} | ADMIN | Update a product |
| DELETE | /api/v1/products/{id} | ADMIN | Delete a product |
| GET | /api/v1/categories | Public | List categories |
| GET | /api/v1/categories/{id} | Public | Get category details |
| POST | /api/v1/categories | ADMIN | Create a category |
| PUT | /api/v1/categories/{id} | ADMIN | Update a category |
| DELETE | /api/v1/categories/{id} | ADMIN | Delete an empty category |
| GET | /api/v1/cart | Authenticated | Get or create the current user's cart |
| POST | /api/v1/cart/items | Authenticated | Add a product to the cart |
| POST | /api/v1/cart/add | Authenticated legacy route | Add a product to the cart |
| PUT | /api/v1/cart/items/{id}?quantity=n | Authenticated | Set a cart item quantity |
| DELETE | /api/v1/cart/items/{id} | Authenticated | Remove a cart item |
| DELETE | /api/v1/cart | Authenticated | Clear the cart |
| POST | /api/v1/orders | Authenticated | Place an order from the current cart |
| GET | /api/v1/orders | Authenticated | List the current user's orders |
| GET | /api/v1/orders/{id} | Owner | Get an order and its details |
| POST | /api/v1/orders/{id}/cancel | Owner | Cancel an eligible order |
| PUT | /api/v1/orders/{id}/status | ADMIN | Advance an order status |
| POST | /api/v1/payments | Owner | Process a simulated payment |
| GET | /api/v1/payments/{id} | Owner | Get payment status |
| GET | /api/v1/admin/products | ADMIN | List products, including inactive items |
| GET | /api/v1/admin/dashboard | ADMIN | Dashboard counts and revenue |
| GET | /api/v1/admin/orders | ADMIN | Paginated order list; optional status filter |
| GET | /api/v1/admin/customers | ADMIN | List customers |
| PUT | /api/v1/admin/customers/{id}/status | ADMIN | Activate/deactivate a customer |
| PUT | /api/v1/admin/inventory/{productId} | ADMIN | Set product stock |
| GET | /api/v1/admin/reports/sales | ADMIN | Count orders by status |
| GET | /api/v1/admin/reports/inventory | ADMIN | List products below the low-stock threshold |

The product, category, cart, order, payment, and user APIs accept their /api aliases. Admin endpoints accept both /api/admin and /api/v1/admin. AuthController also exposes /api/auth/profile.

## Query parameters

Product listing: page (default 0), size (default 12), sort (default id), direction (asc or desc, default asc).

Product search: keyword (or q), categoryId, brandId, minPrice, maxPrice, inStock, page, size, sortBy, direction. Page must be non-negative and size must be 1–100. Search results contain active products only.

Admin product listing accepts page, size, sort, and direction. Admin orders accepts optional status (PENDING, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED), page, and size.

## Request examples

Register a customer:

~~~http
POST /api/v1/auth/register
Content-Type: application/json

{"name":"Example Customer","email":"customer@example.test","password":"Customer123!"}
~~~

Registration returns 201 with name, email, roles, and accessToken. Login uses the same email/password shape and returns 200.

Create an active product as an administrator:

~~~json
{
  "name": "Casa Everyday Cookware Set",
  "description": "Demo cookware product.",
  "price": 2499.00,
  "originalPrice": 2999.00,
  "imageUrl": "https://images.unsplash.com/photo-1556911164-1297abe8527c?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=80&w=800",
  "stock": 12,
  "active": true,
  "category": {"id": 5},
  "brand": {"id": 5}
}
~~~

Active products require a category, brand, and non-blank image URL. Sale price must be positive; stock cannot be negative; originalPrice cannot be lower than price. Category and brand IDs must exist.

Add an item to the cart:

~~~json
{"productId":1,"quantity":1}
~~~

The cart response contains item id, productId, name, price, imageUrl, and quantity, plus subtotal, delivery, and total. Cart item create returns 201; update returns 200; remove and clear return 204.

Place an order and process its demo payment:

~~~http
POST /api/v1/orders
Authorization: Bearer <customer-token>
Content-Type: application/json

{"paymentMethod":"UPI"}
~~~

~~~http
POST /api/v1/payments
Authorization: Bearer <customer-token>
Content-Type: application/json

{"orderId":42,"method":"UPI","result":"SUCCESS"}
~~~

Payment method accepts COD, UPI, or CARD; result accepts SUCCESS or FAIL. The endpoint simulates an outcome and does not contact a provider or handle real card details. Order creation returns 200, snapshots item name and price, checks/decrements stock, and creates a pending payment. Payment processing returns 200. Product/category creation and registration return 201; deletes and logout return 204.

Example authentication response (the JWT value is shortened):

~~~json
{
  "accessToken": "eyJ...",
  "name": "Example Customer",
  "email": "customer@example.test",
  "roles": ["ROLE_USER"]
}
~~~

Example order response (IDs and prices vary with the database):

~~~json
{
  "id": 42,
  "status": "PENDING",
  "total": 2499.00,
  "items": [
    {"productId": 1, "productName": "Example product", "quantity": 1, "unitPrice": 2499.00}
  ]
}
~~~

## Responses and errors

Typical success statuses: 200 for reads/updates, order creation, and payment processing; 201 for registration/product/category/cart-item creation; and 204 for delete/logout. Errors use this JSON structure:

~~~json
{
  "timestamp": "2026-12-09T10:00:00Z",
  "status": 400,
  "errorCode": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "path": "/api/v1/products",
  "fieldErrors": {"name":"must not be blank"}
}
~~~

Common statuses: 400 invalid input, 401 missing/invalid authentication, 403 insufficient role or forbidden ownership, 404 resource not found, 409 duplicate/database conflict, and 422 insufficient stock or payment processing failure. Swagger UI provides generated request/response schemas for the running build.
