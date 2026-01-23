# Part 2: Metrics Testing Guide

## 🎯 What We Added

### 1. **Prometheus Metrics Export**
- Micrometer dependency added to both services
- `/actuator/prometheus` endpoint exposed
- Custom business metrics (orders.created, products.viewed)
- `@Timed` annotations for method-level metrics

### 2. **Prometheus**
- Scrapes metrics from both services every 15s
- Stores time-series data
- Available at: http://localhost:9090

### 3. **Grafana**
- Auto-configured with Prometheus datasource
- Available at: http://localhost:3000
- Credentials: admin/admin

---

## 🧪 Testing Steps

### Step 1: Check Services are Running

```bash
docker-compose ps
```

You should see 4 services running:
- ✅ order-service
- ✅ product-service
- ✅ prometheus
- ✅ grafana

### Step 2: Test Metrics Endpoints

```bash
# Order Service metrics
curl http://localhost:8081/actuator/prometheus | head -20

# Product Service metrics
curl http://localhost:8082/actuator/prometheus | head -20
```

You should see Prometheus format metrics like:
```
# HELP jvm_memory_used_bytes The amount of used memory
# TYPE jvm_memory_used_bytes gauge
jvm_memory_used_bytes{area="heap",id="G1 Eden Space",} 1.2345678E7
```

### Step 3: Generate Some Traffic

```bash
# Run test script to generate metrics
./scripts/test.sh

# Or manual:
curl http://localhost:8082/api/v1/products
curl http://localhost:8082/api/v1/products/1
curl -X POST http://localhost:8081/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"productId": 1, "quantity": 2}'
```

### Step 4: Check Prometheus

1. Open browser: http://localhost:9090
2. Go to **Status → Targets**
3. Verify both services are **UP** (green)

**Screenshot location:** You should see:
```
order-service (1/1 up)
product-service (1/1 up)
prometheus (1/1 up)
```

### Step 5: Query Metrics in Prometheus

Go to **Graph** tab and try these queries:

#### **JVM Metrics**
```promql
# Heap memory usage
jvm_memory_used_bytes{application="order-service",area="heap"}

# CPU usage
process_cpu_usage{application="order-service"}

# Thread count
jvm_threads_live{application="product-service"}
```

#### **HTTP Metrics**
```promql
# Request rate (requests per second)
rate(http_server_requests_seconds_count{application="order-service"}[1m])

# Average response time
rate(http_server_requests_seconds_sum[1m]) / rate(http_server_requests_seconds_count[1m])

# P95 latency
histogram_quantile(0.95, rate(http_server_requests_seconds_bucket[1m]))

# Error rate (5xx errors)
rate(http_server_requests_seconds_count{status=~"5.."}[1m])
```

#### **Custom Business Metrics**
```promql
# Orders created (success)
orders_created_total{status="success"}

# Orders failed
orders_created_total{status="failed"}

# Product views
products_viewed_total

# Order creation duration (P95)
histogram_quantile(0.95, rate(orders_create_seconds_bucket[1m]))
```

### Step 6: Open Grafana

1. Open browser: http://localhost:3000
2. Login: `admin` / `admin`
3. Skip password change (or change it)
4. Go to **Explore** (compass icon on left sidebar)

### Step 7: Create Your First Dashboard

1. Click **+ → Dashboard** (in left sidebar)
2. Click **Add visualization**
3. Select **Prometheus** datasource
4. Try these queries:

**Panel 1: Request Rate**
```promql
sum(rate(http_server_requests_seconds_count[1m])) by (application)
```
- Title: "Request Rate by Service"
- Unit: req/s
- Legend: {{application}}

**Panel 2: Response Time (P95)**
```promql
histogram_quantile(0.95, 
  sum(rate(http_server_requests_seconds_bucket[1m])) by (le, application)
)
```
- Title: "P95 Response Time"
- Unit: seconds
- Legend: {{application}}

**Panel 3: Orders Created**
```promql
sum(increase(orders_created_total[5m])) by (status)
```
- Title: "Orders Created"
- Visualization: Bar gauge
- Legend: {{status}}

**Panel 4: JVM Memory Usage**
```promql
sum(jvm_memory_used_bytes{area="heap"}) by (application) / 1024 / 1024
```
- Title: "Heap Memory Usage (MB)"
- Unit: MB
- Legend: {{application}}

5. Click **Save dashboard** (top right)
6. Name it: "Services Overview"

---

## 📊 Expected Results

### Prometheus Targets
All targets should show:
- State: **UP** (green)
- Last scrape: < 15 seconds ago
- Scrape duration: < 100ms

### Metrics You Should See

**Standard Metrics (from Micrometer):**
- `jvm_memory_*` - Memory usage
- `jvm_gc_*` - Garbage collection
- `jvm_threads_*` - Thread metrics
- `process_cpu_usage` - CPU usage
- `http_server_requests_seconds_*` - HTTP metrics
- `system_cpu_*` - System CPU
- `logback_events_total` - Log events

**Custom Metrics (our code):**
- `orders_created_total{status="success"}` - Successful orders
- `orders_created_total{status="failed"}` - Failed orders
- `products_viewed_total` - Product views
- `orders_create_seconds_*` - Order creation timing
- `orders_get_seconds_*` - Order retrieval timing
- `products_get_seconds_*` - Product retrieval timing

---

## 🎯 Verification Checklist

- [ ] Services built successfully
- [ ] All 4 containers running
- [ ] Prometheus targets are UP
- [ ] Can access /actuator/prometheus endpoints
- [ ] Metrics appear in Prometheus
- [ ] Can query metrics in Prometheus UI
- [ ] Grafana loads successfully
- [ ] Prometheus datasource configured in Grafana
- [ ] Can create visualizations in Grafana
- [ ] Custom business metrics appear

---

## 🐛 Troubleshooting

### Prometheus shows targets as DOWN

```bash
# Check if services are accessible from Prometheus container
docker exec prometheus wget -O- http://order-service:8081/actuator/prometheus

# Check Prometheus logs
docker-compose logs prometheus
```

### Metrics not appearing

```bash
# Verify actuator is exposing metrics
curl http://localhost:8081/actuator

# Should show: prometheus, metrics, health, info

# Check service logs
docker-compose logs order-service
```

### Grafana can't connect to Prometheus

```bash
# Check Grafana logs
docker-compose logs grafana

# Verify datasource
# Go to Grafana → Configuration → Data Sources → Prometheus
# Click "Save & Test" - should show green checkmark
```

---

## 📈 Load Testing (Optional)

Generate more traffic to see metrics change:

```bash
# Simple load test
for i in {1..100}; do
  curl -s http://localhost:8082/api/v1/products/1 > /dev/null
  curl -s -X POST http://localhost:8081/api/v1/orders \
    -H "Content-Type: application/json" \
    -d '{"productId": 1, "quantity": 1}' > /dev/null
  echo "Request $i sent"
done
```

Watch metrics in Prometheus/Grafana update in real-time!

---

## ✅ Part 2 Complete!

You now have:
- ✅ Prometheus collecting metrics
- ✅ Grafana for visualization
- ✅ Custom business metrics
- ✅ HTTP request metrics
- ✅ JVM metrics

**Next: Part 3 - Distributed Tracing with OpenTelemetry + Tempo**
