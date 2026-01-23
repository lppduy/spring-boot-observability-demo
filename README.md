# Spring Boot Observability Demo

Complete observability stack demonstration with 2 microservices showcasing the **Three Pillars of Observability**: Metrics, Traces, and Logs.

## 🎯 Project Overview

This POC demonstrates production-grade observability practices with:
- ✅ **2 Spring Boot Microservices** (Order Service → Product Service)
- ✅ **Metrics**: Prometheus + Grafana
- ✅ **Distributed Tracing**: OpenTelemetry + Tempo
- ✅ **Log Aggregation**: Loki + Promtail
- ✅ **Docker Compose** setup for easy deployment

## 🏗️ Architecture

```
[Client] → [Order Service:8081] → [Product Service:8082]
                 ↓                         ↓
            [Observability Stack]
    ┌──────────────┬──────────────┬──────────────┐
    │  Prometheus  │    Tempo     │     Loki     │
    │   (Metrics)  │   (Traces)   │    (Logs)    │
    └──────────────┴──────────────┴──────────────┘
                        ↓
                   [Grafana]
              (Unified Dashboard)
```

## 📦 Services

### Order Service (Port 8081)
- Create and manage orders
- Calls Product Service to validate products
- Exposes REST API

**Endpoints:**
- `POST /api/v1/orders` - Create order
- `GET /api/v1/orders/{id}` - Get order by ID
- `GET /api/v1/orders` - List all orders

**Architecture Pattern:**
- Interface-based service layer (`IOrderService` + `OrderServiceImpl`)
- Separation of concerns (Controller → Service → Repository)

### Product Service (Port 8082)
- Manage product catalog
- Provides product information
- In-memory H2 database with sample data

**Endpoints:**
- `GET /api/v1/products` - List all products
- `GET /api/v1/products/{id}` - Get product by ID
- `POST /api/v1/products` - Create product

**Architecture Pattern:**
- Interface-based service layer (`IProductService` + `ProductServiceImpl`)
- Separation of concerns (Controller → Service → Repository)

## 🚀 Quick Start

### Prerequisites
- Java 17+
- Maven 3.6+
- Docker & Docker Compose
- 8GB RAM recommended

### Part 1: Run Services ✅

```bash
# Clone repository
git clone https://github.com/lppduy/spring-boot-observability-demo.git
cd spring-boot-observability-demo

# Quick Start
./scripts/build.sh
./scripts/start.sh

# Or rebuild everything (when code changed)
./scripts/build.sh
docker-compose up -d --build

# Or one-liner with rebuild
./scripts/start.sh --rebuild

# Verify services are running
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health

# Test the flow
curl -X POST http://localhost:8081/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"productId": 1, "quantity": 2}'

# Or run all tests with script
./scripts/test.sh
```

**⚡ Performance**: Docker build optimized - only **5-10 seconds** (vs 3-5 minutes before)!

### Part 2: Add Metrics ✅

```bash
# Services already running with Part 1

# Access Prometheus
open http://localhost:9090

# Access Grafana (admin/admin)
open http://localhost:3000

# Test metrics endpoints
curl http://localhost:8081/actuator/prometheus | head -20
curl http://localhost:8082/actuator/prometheus | head -20

# Generate traffic and watch metrics
./scripts/test.sh
```

**See detailed testing guide**: [Part 2: Metrics Testing](docs/part2-metrics-testing.md)

### Part 3: Add Tracing ✅

```bash
# Rebuild services with tracing support
./scripts/build.sh
./scripts/start.sh --rebuild

# Access Tempo
open http://localhost:3200

# Access Grafana and explore traces
open http://localhost:3000
# Navigate to: Explore → Tempo → Search

# Generate traces
./scripts/test.sh

# Or create order manually (creates distributed trace)
curl -X POST http://localhost:8081/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"productId": 1, "quantity": 2}'
```

**See detailed testing guide**: [Part 3: Tracing Testing](docs/part3-tracing-testing.md)

### Part 4: Add Logs ✅

```bash
# Rebuild and restart with logging stack
./scripts/build.sh
./scripts/start.sh --rebuild

# Access Loki API
curl http://localhost:3100/ready

# Access Grafana and explore logs
open http://localhost:3000
# Navigate to: Explore → Loki → Log browser

# Generate logs by creating traffic
./scripts/test.sh

# Query logs with LogQL
# Example: {container="order-service"}
# Example: {level="ERROR"}
# Example: {container="order-service"} |= "order"
```

**See detailed testing guide**: [Part 4: Logs Testing](docs/part4-logs-testing.md)

## 🧪 Testing

### Quick Test (Automated)

```bash
# Run all test scenarios
./scripts/test.sh
```

This will test:
- ✅ List all products
- ✅ Get specific product
- ✅ Create order
- ✅ Get order
- ✅ List all orders
- ✅ Error handling (invalid product)

### Manual Testing

```bash
# Create products
curl -X POST http://localhost:8082/api/v1/products \
  -H "Content-Type: application/json" \
  -d '{"name": "Laptop", "price": 1299.99, "stock": 50}'

curl -X POST http://localhost:8082/api/v1/products \
  -H "Content-Type: application/json" \
  -d '{"name": "Mouse", "price": 29.99, "stock": 200}'

# List products
curl http://localhost:8082/api/v1/products

# Create order
curl -X POST http://localhost:8081/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"productId": 1, "quantity": 2}'

# List orders
curl http://localhost:8081/api/v1/orders
```

## 📊 Observability Stack (Complete Setup)

| Component | Port | Purpose | Status |
|-----------|------|---------|--------|
| Order Service | 8081 | Main application | ✅ Part 1 |
| Product Service | 8082 | Product catalog | ✅ Part 1 |
| Prometheus | 9090 | Metrics collection | ✅ Part 2 |
| Grafana | 3000 | Dashboards | ✅ Part 2 |
| Tempo | 3200, 4317, 4318 | Distributed tracing | ✅ Part 3 |
| Loki | 3100 | Log aggregation | ✅ Part 4 |
| Promtail | 9080 | Log shipping | ✅ Part 4 |

## 📖 Documentation

- [Part 1: Services Setup](docs/part1-services.md) ✅
- [Part 2: Metrics Testing](docs/part2-metrics-testing.md) ✅
- [Part 3: Tracing Testing](docs/part3-tracing-testing.md) ✅
- [Part 4: Logs Testing](docs/part4-logs-testing.md) ✅

## 🛠️ Tech Stack

- **Framework**: Spring Boot 3.2.x
- **Language**: Java 17
- **Database**: H2 (in-memory)
- **Metrics**: Micrometer + Prometheus
- **Tracing**: OpenTelemetry
- **Logging**: Logback + Logstash Encoder
- **Containerization**: Docker

## 📝 Project Structure

```
.
├── services/
│   ├── order-service/          # Order management service
│   └── product-service/        # Product catalog service
├── config/                     # Configuration files
│   ├── prometheus/
│   ├── tempo/
│   ├── loki/
│   └── grafana/
├── scripts/                    # Utility scripts
├── docs/                       # Documentation
└── docker-compose.yml          # Orchestration
```

## 🎓 Learning Objectives

After completing this POC, you will understand:

1. **Metrics**: How to expose and collect application metrics
2. **Tracing**: How to track requests across microservices
3. **Logging**: How to aggregate and correlate logs
4. **Correlation**: How to link metrics, traces, and logs together
5. **Visualization**: How to create meaningful dashboards

## 🐛 Troubleshooting

### Services won't start
```bash
# Check logs
docker-compose logs order-service
docker-compose logs product-service

# Restart services
docker-compose restart
```

### Port already in use
```bash
# Check what's using the port
lsof -i :8081
lsof -i :8082

# Stop and remove containers
docker-compose down
```

## 📄 License

MIT License - Feel free to use this for learning!

## 👨‍💻 Author

Built as a learning POC for microservices observability.

---

**Current Progress**: Part 4/4 ✅ All Observability Pillars Complete! 🎉

**The Three Pillars of Observability:**
- ✅ **Metrics** (Prometheus + Grafana) - What is happening?
- ✅ **Traces** (OpenTelemetry + Tempo) - Why is it happening?
- ✅ **Logs** (Loki + Promtail) - What exactly happened?
