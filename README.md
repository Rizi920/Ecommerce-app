# Ecommerce Product & Inventory API

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

A **Spring Boot 3** REST API for the back office of an online shop: manage products, track stock with a
full audit trail, record sales and report revenue over any period.

## Features

- **Products**: create, read, update and delete. Registering a product also creates its inventory record.
- **Inventory**: current stock per product, a low-stock report, and stock updates that are written to an
  **inventory log** (previous quantity, new quantity, who changed it and when).
- **Sales**: recording a sale checks and reduces stock in the same transaction and stores the total amount.
  Overselling is rejected with `409 Conflict`.
- **Reporting**: revenue for the last day, week, month or year or a custom date range, side-by-side comparison
  of two periods, and sales by date range, product or category.
- **Consistent errors**: invalid input returns `400`, missing records `404`, broken business rules `409`, all as
  RFC 7807 `application/problem+json` bodies.

## Tech stack

Java 17 · Spring Boot 3 (Web, Data JPA) · Hibernate · MySQL 8 · Lombok · Maven ·
JUnit 5, Mockito, MockMvc and H2 for tests · GitHub Actions CI

## Architecture

```
controller/   REST endpoints (Product, Inventory, Sales)
service/      business rules, one transaction per operation
repository/   Spring Data JPA repositories
entity/       Product, Inventory, InventoryLog, Sale
exception/    domain exceptions + global handler mapping them to HTTP status codes
```

## Getting started

### Prerequisites

- Java 17 or newer
- MySQL 8 running locally (the database is created on first start)

### Run

```bash
git clone https://github.com/Rizi920/Ecommerce-app.git
cd Ecommerce-app
DB_USERNAME=root DB_PASSWORD=your_password ./mvnw spring-boot:run
```

The API listens on `http://localhost:8080`. Configuration is read from environment variables:

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/ecommerce_db?createDatabaseIfNotExist=true` | JDBC URL |
| `DB_USERNAME` | `root` | Database user |
| `DB_PASSWORD` | *(empty)* | Database password |
| `JPA_DDL_AUTO` | `create` | `create` rebuilds the schema and loads demo data from `import.sql` on every start; use `update` to keep data |

### Test

```bash
./mvnw verify
```

Tests run against an in-memory H2 database, so no MySQL is needed. They cover the sale and revenue rules
(unit tests with Mockito) and the main API flows end to end (MockMvc).

## API reference

### Products `/api/products`

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/products/register` | Create a product (`{"name","category","price"}`); starts with 20 units in stock. Returns `201`. |
| GET | `/api/products` | List products |
| GET | `/api/products/{id}` | Get one product |
| PUT | `/api/products/{id}` | Update name, category and price |
| DELETE | `/api/products/{id}` | Delete a product and its inventory; `409` if it already has sales |

### Inventory `/api/inventory`

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/inventory` | Stock for all products |
| GET | `/api/inventory/{productId}` | Stock for one product |
| GET | `/api/inventory/{productId}/history` | Stock change log for one product, newest first |
| GET | `/api/inventory/low-stock?threshold=10` | Products at or below the threshold |
| PUT | `/api/inventory/update?productId=1&quantity=50&updatedBy=alice` | Set stock and log the change |
| DELETE | `/api/inventory/{id}` | Delete an inventory record |

### Sales `/api/sales`

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/sales/create?productId=1&quantity=2` | Record a sale and reduce stock. Returns `201`, or `409` if stock is too low. |
| GET | `/api/sales/{id}` | Get one sale |
| DELETE | `/api/sales/{id}` | Delete a sale |
| GET | `/api/sales/revenue?period=monthly` | Revenue for `daily`, `weekly`, `monthly` or `yearly`, or pass `start` and `end` (`YYYY-MM-DD`) |
| GET | `/api/sales/compare?start1=&end1=&start2=&end2=` | Revenue of two date ranges side by side |
| GET | `/api/sales/by-date?start=&end=` | Sales in a date range |
| GET | `/api/sales/by-product/{productId}` | Sales of one product |
| GET | `/api/sales/by-category?category=Books` | Sales in a category |

### Example

```bash
curl -X POST localhost:8080/api/products/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Mechanical keyboard","category":"Electronics","price":79.99}'

curl -X POST 'localhost:8080/api/sales/create?productId=5&quantity=2'
curl 'localhost:8080/api/sales/revenue?period=weekly'
```

## License

[MIT](LICENSE)
