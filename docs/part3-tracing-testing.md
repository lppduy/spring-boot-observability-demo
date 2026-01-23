# Part 3: Distributed Tracing Testing Guide

## 📋 Table of Contents

1. [Overview](#overview)
2. [Starting the System](#starting-the-system)
3. [Accessing Tempo](#accessing-tempo)
4. [Generating Traces](#generating-traces)
5. [Viewing Traces in Grafana](#viewing-traces-in-grafana)
6. [Analyzing Distributed Traces](#analyzing-distributed-traces)
7. [Custom Spans](#custom-spans)
8. [Correlation with Metrics](#correlation-with-metrics)
9. [Tips & Troubleshooting](#tips--troubleshooting)

---

## 🎯 Overview

**Distributed Tracing** helps you track a request from when it enters the system until completion, passing through multiple services.

### Components

- **OpenTelemetry**: Industry-standard instrumentation for collecting traces
- **Tempo**: Grafana's trace storage backend
- **Grafana**: UI for visualizing and analyzing traces
- **Micrometer Tracing**: Bridge between Spring Boot and OpenTelemetry

### Key Concepts

- **Trace**: A complete request journey through the entire system
- **Span**: A unit of work within a trace (e.g., API call, DB query)
- **Trace ID**: Unique identifier for a trace
- **Span ID**: Unique identifier for a span within a trace
- **Parent-Child Relationship**: Hierarchical relationship between spans

---

## 🚀 Starting the System

### Step 1: Rebuild services (code has changed)

```bash
cd /Users/lppduy/learn/spring-boot-observability-demo
./scripts/build.sh
```

**Expected output:**
```
🔨 Building services...
📦 Building Order Service...
✅ Order Service built successfully
📦 Building Product Service...
✅ Product Service built successfully
✅ All services built successfully!
```

### Step 2: Start with Docker image rebuild

```bash
./scripts/start.sh --rebuild
```

**Expected output:**
```
🔄 Rebuilding Docker images...
📦 Rebuilding JARs with Maven...
✅ JARs rebuilt successfully
🐳 Starting observability stack...
[+] Running 5/5
 ✔ Container product-service  Started
 ✔ Container tempo            Started
 ✔ Container order-service    Started
 ✔ Container prometheus       Started
 ✔ Container grafana          Started
✅ All services are running!

🔍 Waiting for services to be healthy...
⏳ Checking order-service health...
✅ order-service is healthy!
⏳ Checking product-service health...
✅ product-service is healthy!

🎉 Observability stack is ready!

📊 Access points:
   Order Service:   http://localhost:8081
   Product Service: http://localhost:8082
   Prometheus:      http://localhost:9090
   Grafana:         http://localhost:3000 (admin/admin)
   Tempo:           http://localhost:3200
```

### Step 3: Verify Tempo is running

```bash
docker ps | grep tempo
```

Or check Tempo API:

```bash
curl http://localhost:3200/ready
```

**Response:** `ready`

---

## 🔍 Accessing Tempo

### Tempo API Endpoints

```bash
# Check Tempo health
curl http://localhost:3200/ready

# Check Tempo status
curl http://localhost:3200/status
```

---

## 📝 Generating Traces

### Create Sample Data

Run the test script to generate traces:

```bash
./scripts/test.sh
```

Or manually:

```bash
# 1. Create a product
curl -X POST http://localhost:8082/api/v1/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "MacBook Pro M3",
    "price": 2499.99,
    "stock": 50
  }'

# Output: {"id":1,"name":"MacBook Pro M3","price":2499.99,"stock":50,"createdAt":"2024-01-23T10:00:00"}

# 2. Create an order (generates distributed trace)
curl -X POST http://localhost:8081/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{
    "productId": 1,
    "quantity": 2
  }'

# Output: {"id":1,"productId":1,"productName":"MacBook Pro M3","quantity":2,"totalPrice":4999.98,"status":"CREATED","createdAt":"2024-01-23T10:00:01"}
```

### Generate Multiple Traces for Analysis

```bash
# Create another product
curl -X POST http://localhost:8082/api/v1/products \
  -H "Content-Type: application/json" \
  -d '{"name": "iPhone 15 Pro", "price": 1199.99, "stock": 100}'

# Create multiple orders
for i in {1..5}; do
  curl -X POST http://localhost:8081/api/v1/orders \
    -H "Content-Type: application/json" \
    -d "{\"productId\": 1, \"quantity\": $i}"
  sleep 1
done
```

---

## 📊 Viewing Traces in Grafana

### Step 1: Login to Grafana

1. Open browser: `http://localhost:3000`
2. Login with `admin/admin`

### Step 2: Verify Tempo Datasource

1. Go to **Configuration** (⚙️) > **Data Sources**
2. Check that **Tempo** is in the list
3. Click on **Tempo** > **Test** to verify connection

**Expected result:** "Data source is working"

### Step 3: Explore Traces

1. Go to **Explore** (🧭) in the sidebar
2. Select **Tempo** from the datasource dropdown
3. Select the **Search** tab

### Step 4: Search for Traces

**Option 1: Search by Service Name**
- Service Name: `order-service`
- Click **Run Query**

**Option 2: Search by Span Name**
- Span Name: `orders.create`
- Click **Run Query**

**Option 3: Search by Time Range**
- Select time range in the top right corner (e.g., Last 15 minutes)

### Step 5: View Trace Details

1. Click on a trace in the results
2. You will see the **Trace View** with:
   - Timeline of the entire trace
   - Spans in chronological order
   - Parent-child relationships

---

## 🔬 Analyzing Distributed Traces

### Trace Structure When Creating an Order

When you call `POST /api/v1/orders`, the trace structure will be:

```
[ROOT SPAN] POST /api/v1/orders (order-service)
│
├── [SPAN] orders.create (OrderServiceImpl.createOrder)
│   │
│   ├── [SPAN] order.fetch-product (Custom Observation)
│   │   │
│   │   └── [SPAN] GET /api/v1/products/{id} (Feign Client → product-service)
│   │       │
│   │       └── [SPAN] products.get (ProductServiceImpl.getProduct)
│   │           │
│   │           └── [SPAN] product.fetch-from-db (Custom Observation)
│   │
│   ├── [SPAN] order.validate-stock (Custom Observation)
│   │
│   └── [SPAN] order.save-to-db (Custom Observation)
```

### Important Information in Traces

1. **Duration**: Time taken by each span
2. **Tags/Attributes**: Metadata like `http.method`, `http.status_code`, `productId`
3. **Service Name**: Which service processed this span
4. **Span Name**: Name of the operation

### Example Analysis

```
Trace ID: a1b2c3d4e5f6g7h8

Total Duration: 125ms

├── POST /api/v1/orders (order-service) - 125ms
│   ├── orders.create - 120ms
│   │   ├── order.fetch-product - 80ms
│   │   │   └── GET /api/v1/products/1 (product-service) - 75ms
│   │   │       ├── products.get - 70ms
│   │   │       │   └── product.fetch-from-db - 55ms (includes Thread.sleep(50))
│   │   ├── order.validate-stock - 5ms
│   │   └── order.save-to-db - 10ms
```

**Insights:**
- Most of the time (80ms/125ms = 64%) is spent calling Product Service
- DB query in Product Service takes 55ms (includes 50ms simulated delay)
- Validation and order saving are very fast (< 15ms)

---

## 🎨 Custom Spans

### Custom Spans in Code

We added custom spans using the `Observation` API:

**Order Service:**
```java
// Custom span to fetch product
ProductDTO product = Observation.createNotStarted("order.fetch-product", observationRegistry)
    .lowCardinalityKeyValue("productId", request.getProductId().toString())
    .observe(() -> {
        return productClient.getProduct(request.getProductId());
    });

// Custom span to validate stock
Observation.createNotStarted("order.validate-stock", observationRegistry)
    .lowCardinalityKeyValue("productId", product.getId().toString())
    .observe(() -> {
        if (product.getStock() < request.getQuantity()) {
            throw new RuntimeException("Insufficient stock");
        }
    });
```

**Product Service:**
```java
// Custom span to fetch from DB
return Observation.createNotStarted("product.fetch-from-db", observationRegistry)
    .lowCardinalityKeyValue("productId", id.toString())
    .observe(() -> {
        return productRepository.findById(id).orElseThrow(...);
    });
```

### Benefits of Custom Spans

1. **Granularity**: Track each step in business logic in detail
2. **Tags**: Add metadata like `productId` for filtering/searching
3. **Performance**: Identify specific bottlenecks
4. **Debugging**: Easily find where errors occur

---

## 🔗 Correlation with Metrics

### View Metrics Related to Traces

1. In **Trace View**, click on a span
2. You will see the **Attributes** tab with:
   - `http.method`
   - `http.status_code`
   - `http.url`
   - Custom tags like `productId`

### Link Traces with Metrics in Grafana

**Method 1: From Trace → Metrics**

1. In Trace View, click on the `orders.create` span
2. Click **View metrics** (if available)
3. Grafana will automatically create a Prometheus query with the same time range

**Method 2: From Metrics → Traces**

1. Go to **Explore** > **Prometheus**
2. Query: `rate(http_server_requests_seconds_count{uri="/api/v1/orders"}[5m])`
3. In the graph, click on a data point
4. Select **Tempo** to view traces at that time

### Trace ID in Logs

Thanks to the `[%X{traceId}/%X{spanId}]` configuration in `application.yml`, logs will contain the Trace ID:

```bash
# View order-service logs
docker logs order-service -f

# Output:
2024-01-23 10:00:01 [http-nio-8081-exec-1] INFO  [a1b2c3d4e5f6g7h8/1234567890abcdef] c.e.o.service.impl.OrderServiceImpl - Creating order for productId=1, quantity=2
```

You can copy the `traceId` and search in Tempo to view the complete trace!

---

## 💡 Tips & Troubleshooting

### Tips

1. **Adjust Sampling Rate**
   - Default: `probability: 1.0` (100% of traces)
   - Production: reduce to `0.1` (10%) to save storage

2. **Filter Traces Effectively**
   - Search by `http.status_code=500` to find errors
   - Search by `service.name=order-service` to view traces from one service
   - Search by custom tags like `productId`

3. **Analyze Slow Requests**
   - Sort traces by duration (longest first)
   - Look for spans with unusually high duration

4. **Compare Normal vs Slow Traces**
   - Select 2 traces: one fast, one slow
   - Compare to find bottlenecks

### Troubleshooting

**❌ Problem: No traces visible in Tempo**

✅ **Solutions:**
```bash
# 1. Check Tempo logs
docker logs tempo

# 2. Check if services are sending traces
docker logs order-service | grep -i "trace"

# 3. Verify Tempo endpoint
curl http://localhost:3200/ready

# 4. Check if application.yml has tracing config
grep -A 5 "tracing:" services/order-service/src/main/resources/application.yml
```

**❌ Problem: Traces don't have child spans from Product Service**

✅ **Solutions:**
- Verify both services have OpenTelemetry dependencies
- Check network between services: `docker network inspect observability-network`
- Verify Feign Client propagates trace context (default behavior)

**❌ Problem: Custom spans don't appear**

✅ **Solutions:**
```bash
# Verify ObservationRegistry is injected
# Check service startup logs for:
# "ObservationRegistry configured"

# If not, check dependencies in pom.xml:
grep -A 2 "micrometer-tracing" services/order-service/pom.xml
```

**❌ Problem: Grafana cannot connect to Tempo**

✅ **Solutions:**
```bash
# 1. Check Tempo container
docker ps | grep tempo

# 2. Test from Grafana container
docker exec -it grafana sh
wget -O- http://tempo:3200/ready

# 3. Check datasource config
cat config/grafana/provisioning/datasources/datasources.yml
```

---

## 🎓 Analysis Questions

### Question 1: Why do we need Distributed Tracing?

**Answer:**
- In microservices, a request passes through multiple services
- Without tracing, it's very difficult to debug when errors occur or performance degrades
- Tracing helps see the "big picture" and identify bottlenecks

### Question 2: What's the difference between Metrics and Traces?

**Answer:**

| Aspect | Metrics | Traces |
|--------|---------|--------|
| **Purpose** | Measure aggregates (averages, rates) | Track individual requests |
| **Data Volume** | Low (aggregated) | High (raw events) |
| **Use Case** | Monitoring, Alerting | Debugging, Performance Analysis |
| **Example** | "Average response time = 100ms" | "Request X took 200ms due to slow DB" |

### Question 3: When should you use Custom Spans?

**Answer:**
- When you want to track specific operations in business logic
- When you need to add metadata (tags) for filtering/analysis
- When you want to identify bottlenecks in more detail
- **Note:** Don't create too many, as it makes traces complex and wastes storage

### Question 4: OpenTelemetry vs Micrometer Tracing?

**Answer:**
- **OpenTelemetry**: Industry standard, vendor-neutral
- **Micrometer Tracing**: Spring Boot's abstraction layer
- Micrometer uses OpenTelemetry underneath via a "bridge"
- Benefit: Spring Boot code doesn't depend on specific OpenTelemetry APIs

---

## 📚 Next Steps

After mastering Part 3, you now know:
- ✅ What Distributed Tracing is and why it's needed
- ✅ How OpenTelemetry and Tempo work
- ✅ How to visualize and analyze traces in Grafana
- ✅ How to create custom spans to track business logic
- ✅ How to correlate Traces, Metrics, and Logs

**Next: Part 4 - Logs with Loki & Promtail**

---

## 📖 References

- [Grafana Tempo Documentation](https://grafana.com/docs/tempo/latest/)
- [OpenTelemetry Java SDK](https://opentelemetry.io/docs/instrumentation/java/)
- [Spring Boot Observability](https://spring.io/blog/2022/10/12/observability-with-spring-boot-3)
- [Micrometer Tracing](https://micrometer.io/docs/tracing)
