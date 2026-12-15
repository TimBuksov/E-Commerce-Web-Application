# E-Commerce Web Application

A full-stack demo storefront that connects a React shopping experience to a Java REST API. The application demonstrates product browsing, cart management, server-side inventory validation and persistent demo order creation without processing real payments.

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring%20Boot](https://img.shields.io/badge/Spring%20Boot-3.5.6-6db33f)
![React](https://img.shields.io/badge/React-19-149eca)
![Database](https://img.shields.io/badge/Database-H2-336699)
![Build](https://img.shields.io/badge/Build-Maven-C71A36)


## Screenshots

### Product Catalog

Browse available products, search the catalog, view prices,
and check real-time product availability.

![Product Catalog](docs/screenshots/product-catalog.png)

### Shopping Cart

Add products to the shopping cart, manage quantities,
and review the calculated order total before checkout.

![Shopping Cart](docs/screenshots/shopping-cart.png)

### Order Confirmation

Create a demo order with server-side inventory validation.
The application generates an order confirmation with a unique
order ID and the final total. No real payments are processed.

![Order Confirmation](docs/screenshots/order-confirmation.png)


Screenshot gallery is being prepared. See the [capture checklist](docs/screenshots/README.md).

## Key features

- Browse a seeded catalog of four products with prices and available stock; product-name search is supported by the API.
- Add and remove products from the cart, review quantities and calculated totals, and submit a demo checkout form.
- Validate customer details, quantities, stock availability and duplicate product IDs on the server.
- Calculate authoritative order totals using `BigDecimal` and persist order details as JSON.
- Use transactional checkout and pessimistic database locks to prevent concurrent orders from overselling stock; roll back changes on failure.
- Refresh inventory after checkout and show success or error feedback.

## Architecture

```mermaid
flowchart LR
    UI[React storefront] --> Proxy[Vite API proxy]
    Proxy --> API[StoreController]
    API --> PR[ProductRepository]
    API --> CS[CheckoutService]
    CS --> PR
    CS --> OR[OrderRepository]
    PR --> DB[(H2 database)]
    OR --> DB
```

The storefront uses React 19 and Vite 6. Spring Boot exposes the REST API, Spring Data JPA handles persistence, and `CheckoutService` owns the transactional checkout logic. `SeedData` initializes the catalog when the product table is empty.

## Getting started

**Requirements:** JDK 21, Maven 3.9+, Node.js 20.19+ or 22.12+, and npm.

Terminal 1 (repository root):

```bash
mvn spring-boot:run
```

Terminal 2 (repository root):

```bash
cd frontend
npm ci
npm run dev
```

Open [http://localhost:5173](http://localhost:5173). The backend runs on port **8082** by default; Vite proxies `/api` requests to it. Keep both terminals running.

## Configuration

The application uses a file-backed H2 database under `data/`. Local data is ignored by Git. Optional environment variables: `PORT`, `DB_URL`, `DB_USER`, and `DB_PASSWORD`. The H2 web console is disabled.

## REST API

Base URL: `http://localhost:8082/api`

| Method | Endpoint | Description |
| --- | --- | --- |
| GET | `/products` | List products; optional `?search=mouse` filters by name |
| POST | `/orders` | Create a demo order and reduce stock (201) |

Example checkout request (`POST /api/orders`):

```json
{
  "customerName": "Sample User",
  "email": "sample@example.com",
  "items": [{"productId": 1, "quantity": 2}]
}
```

Use an existing product ID from `GET /api/products`. A successful response includes `orderId`, `total` and `status` (`DEMO_ORDER_CREATED`). Invalid cart data or insufficient stock returns HTTP 400.

## Development and testing

From the repository root:

```bash
mvn spotless:apply
mvn clean test
mvn spotless:check
```

GitHub Actions runs Java formatting checks and backend tests on pushes and pull requests. It also checks frontend formatting with Prettier 3.6.2.

### Test coverage

`CheckoutTest` covers successful checkout and stock updates, rollback on insufficient stock, and concurrent requests competing for the final unit.

To verify the frontend build:

```bash
cd frontend
npm ci
npm run build
```

CI also installs frontend dependencies and builds the React app. To format frontend source from the repository root:

```bash
npx --yes prettier@3.6.2 --write 'frontend/**/*.{js,jsx,html,css}' '!**/node_modules/**' '!**/dist/**'
```

## Scope and future improvements

This is a local portfolio demo, not a production shop. It has no authentication, admin panel, real payments, tax calculation or shipping. Do not expose checkout publicly or use real customer data.

Potential improvements include user authentication, admin role-based access, database migrations, PostgreSQL, checkout idempotency, a payment sandbox and broader integration tests.
