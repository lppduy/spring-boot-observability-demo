# Part 1: Services Setup

This document covers the setup of the two core microservices: Order Service and Product Service.

## Architecture Overview

```
[Client]
   ↓
[Order Service:8081]
   ↓ (Feign Client)
[Product Service:8082]
   ↓
[H2 Database (In-Memory)]
```

## Services

### Order Service

**Port:** 8081  
**Purpose:** Manages customer orders

**Technology Stack:**
- Spring Boot 3.2.1
- Spring Data JPA
- Spring Cloud OpenFeign
- H2 Database (in-memory)
- Lombok

**Endpoints:**

| Method | Endpoint | Description | Example |
|--------|----------|-------------|---------|
| POST | `/api/orders` | Create new order | `{"productId": 1, "quantity": 2}` |
| GET | `/api/orders/{id}` | Get order by ID | `/api/orders/1` |
| GET | `/api/orders` | List all orders | `/api/orders` |

**Business Logic:**
1. Receives order request with productId and quantity
2. Calls Product Service via Feign client to validate product exists
3. Checks if sufficient stock is available
4. Calculates total price
5. Saves order to database
6. Returns order confirmation

**Example Request:**
```bash
curl -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "productId": 1,
    "quantity": 2
  }'
```

**Example Response:**
```json
{
  "id": 1,
  "productId": 1,
  "productName": "Laptop",
  "quantity": 2,
  "totalPrice": 2599.98,
  "status": "CREATED",
  "createdAt": "2026-01-22T21:30:00"
}
```

### Product Service

**Port:** 8082  
**Purpose:** Manages product catalog

**Technology Stack:**
- Spring Boot 3.2.1
- Spring Data JPA
- H2 Database (in-memory)
- Lombok

**Endpoints:**

| Method | Endpoint | Description | Example |
|--------|----------|-------------|---------|
| POST | `/api/products` | Create new product | `{"name": "Phone", "price": 799.99, "stock": 100}` |
| GET | `/api/products/{id}` | Get product by ID | `/api/products/1` |
| GET | `/api/products` | List all products | `/api/products` |

**Pre-loaded Data:**

The service initializes with 4 sample products:

1. **Laptop** - $1,299.99 (50 in stock)
2. **Mouse** - $29.99 (200 in stock)
3. **Keyboard** - $79.99 (150 in stock)
4. **Monitor** - $399.99 (75 in stock)

**Example Request:**
```bash
curl http://localhost:8082/api/products/1
```

**Example Response:**
```json
{
  "id": 1,
  "name": "Laptop",
  "price": 1299.99,
  "stock": 50,
  "createdAt": "2026-01-22T21:25:00"
}
```

## Setup Instructions

### Prerequisites

- Java 17 or higher
- Maven 3.6+
- Docker & Docker Compose
- curl (for testing)
- jq (optional, for JSON formatting)

### Build Services

```bash
# Option 1: Using the build script
./scripts/build.sh

# Option 2: Manual build
cd services/order-service
mvn clean package
cd ../..

cd services/product-service
mvn clean package
cd ../..
```

### Start Services

```bash
# Option 1: Using the start script
./scripts/start.sh

# Option 2: Docker Compose directly
docker-compose up -d

# View logs
docker-compose logs -f
```

### Verify Services

```bash
# Check health
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health

# Expected output:
# {"status":"UP"}
```

### Run Tests

```bash
./scripts/test.sh
```

## Testing Scenarios

### Scenario 1: Happy Path

```bash
# 1. List products
curl http://localhost:8082/api/products

# 2. Create order for Laptop (id=1)
curl -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{"productId": 1, "quantity": 2}'

# 3. Verify order was created
curl http://localhost:8081/api/orders
```

### Scenario 2: Product Not Found

```bash
# Try to order non-existent product
curl -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{"productId": 999, "quantity": 1}'

# Expected: Error message "Product not found: 999"
```

### Scenario 3: Insufficient Stock

```bash
# Try to order more than available stock
curl -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{"productId": 2, "quantity": 500}'

# Expected: Error message "Insufficient stock"
```

## Database Access

Both services use H2 in-memory database with console enabled.

**Order Service H2 Console:**
- URL: http://localhost:8081/h2-console
- JDBC URL: `jdbc:h2:mem:orderdb`
- Username: `sa`
- Password: (empty)

**Product Service H2 Console:**
- URL: http://localhost:8082/h2-console
- JDBC URL: `jdbc:h2:mem:productdb`
- Username: `sa`
- Password: (empty)

## Service Communication

Order Service uses **Spring Cloud OpenFeign** to communicate with Product Service:

```java
@FeignClient(name = "product-service", url = "${product.service.url}")
public interface ProductClient {
    @GetMapping("/api/products/{id}")
    ProductDTO getProduct(@PathVariable("id") Long id);
}
```

Configuration in `application.yml`:
```yaml
product:
  service:
    url: http://product-service:8082
```

## Troubleshooting

### Services won't start

```bash
# Check if ports are already in use
lsof -i :8081
lsof -i :8082

# Check Docker logs
docker-compose logs order-service
docker-compose logs product-service
```

### Connection refused between services

```bash
# Verify both services are on the same network
docker network inspect spring-boot-observability-demo_observability-network

# Check service names resolve correctly
docker exec order-service ping product-service
```

### Build fails

```bash
# Clean Maven cache
cd services/order-service
mvn clean
cd ../..

cd services/product-service
mvn clean
cd ../..

# Rebuild
./scripts/build.sh
```

## What's Next?

✅ **Part 1 Complete!** You now have 2 working microservices.

**Part 2: Metrics** will add:
- Prometheus for metrics collection
- Grafana for visualization
- Custom business metrics
- JVM metrics monitoring

---

**Files in this part:**
- `services/order-service/` - Order management service
- `services/product-service/` - Product catalog service
- `docker-compose.yml` - Container orchestration
- `scripts/` - Helper scripts
