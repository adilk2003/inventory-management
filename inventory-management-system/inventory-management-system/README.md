# Inventory & Order Management System

A RESTful backend for managing product inventory and customer orders, built with Spring Boot. Includes JWT-based authentication, role-based authorization, Redis caching, and a layered Controller → Service → Repository architecture.

## Tech Stack

- **Language/Framework:** Java 17, Spring Boot 3.2
- **Security:** Spring Security, JWT (JJWT)
- **Persistence:** Spring Data JPA / Hibernate, MySQL 8
- **Caching:** Redis (Spring Cache abstraction)
- **Testing:** JUnit 5, Mockito, AssertJ
- **Build/CI:** Maven, Docker, GitHub Actions

## Architecture

```
Controller  →  Service (interface + impl)  →  Repository  →  Database
                     ↑
                Redis cache (product lookups, low-stock report)
```

- Controllers only handle HTTP concerns (status codes, request/response mapping) and delegate everything else to services.
- Services contain business rules — stock validation, order total calculation, cache eviction — and are unit-tested in isolation using Mockito.
- A global `@RestControllerAdvice` translates domain exceptions (`ResourceNotFoundException`, `InsufficientStockException`, etc.) into consistent JSON error responses.
- Placing an order and decrementing stock happen inside a single `@Transactional` boundary, so a failure partway through an order rolls back cleanly.

## Getting Started

### Option 1: Docker Compose (recommended)

```bash
docker-compose up --build
```

This starts MySQL, Redis, and the application together. The API will be available at `http://localhost:8080`.

### Option 2: Run locally

Requires JDK 17, Maven, a running MySQL instance, and a running Redis instance.

```bash
mvn clean install
mvn spring-boot:run
```

Configure connection details via environment variables (see `application.yml`): `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PORT`, `JWT_SECRET`.

### Running tests

```bash
mvn test
```

## API Overview

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register a new user |
| POST | `/api/auth/login` | Public | Authenticate and receive a JWT |
| POST | `/api/products` | ADMIN, MANAGER | Create a product |
| GET | `/api/products/{id}` | Authenticated | Get product by id (cached) |
| GET | `/api/products?name=` | Authenticated | Search/paginate products |
| GET | `/api/products/low-stock` | ADMIN, MANAGER | Products at/below reorder threshold |
| PUT | `/api/products/{id}` | ADMIN, MANAGER | Update a product |
| DELETE | `/api/products/{id}` | ADMIN | Delete a product |
| POST | `/api/orders` | Authenticated | Place an order (decrements stock) |
| GET | `/api/orders/{orderNumber}` | Authenticated | Get order details |
| GET | `/api/orders?status=` | Authenticated | List/filter orders |
| PATCH | `/api/orders/{orderNumber}/status` | ADMIN, MANAGER | Update order status |
| DELETE | `/api/orders/{orderNumber}` | ADMIN, MANAGER | Cancel an order |

All endpoints except `/api/auth/**` require an `Authorization: Bearer <token>` header.

### Example: Register + Login

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Passw0rd!","email":"admin@example.com","role":"ADMIN"}'

curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Passw0rd!"}'
```

### Example: Create a product

```bash
curl -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"name":"Wireless Mouse","sku":"SKU-001","price":19.99,"quantityInStock":50,"reorderThreshold":10}'
```

## CI/CD

`.github/workflows/ci.yml` builds the project and runs the full test suite on every push and pull request to `main`.

## Notes

- `ddl-auto: update` is convenient for local/demo use; swap in Flyway or Liquibase migrations before treating this as production-ready.
- The JWT secret in `application.yml` is a placeholder — override it with a real secret via the `JWT_SECRET` environment variable in any real deployment.
