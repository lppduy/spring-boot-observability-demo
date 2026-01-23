# Part 4: Log Aggregation Testing Guide

## 📋 Table of Contents

1. [Overview](#overview)
2. [Starting the System](#starting-the-system)
3. [Accessing Loki](#accessing-loki)
4. [Viewing Logs in Grafana](#viewing-logs-in-grafana)
5. [Log Correlation with Traces](#log-correlation-with-traces)
6. [LogQL Queries](#logql-queries)
7. [Common Use Cases](#common-use-cases)
8. [Tips & Troubleshooting](#tips--troubleshooting)

---

## 🎯 Overview

**Log Aggregation** collects logs from all services into a centralized location, making it easy to search, filter, and correlate logs with metrics and traces.

### Components

- **Loki**: Grafana's log aggregation system (like Prometheus, but for logs)
- **Promtail**: Log shipper that collects logs from Docker containers
- **Grafana**: UI for querying and visualizing logs
- **LogQL**: Loki's query language (similar to PromQL)

### Key Concepts

- **Log Stream**: A set of logs with the same set of labels
- **Labels**: Key-value pairs used to organize and query logs (e.g., `container`, `level`, `trace_id`)
- **Log Entry**: A single log line with timestamp and content
- **Log Correlation**: Linking logs to traces and metrics

---

## 🚀 Starting the System

### Step 1: Rebuild and start all services

```bash
cd /Users/lppduy/learn/spring-boot-observability-demo
./scripts/build.sh
./scripts/start.sh --rebuild
```

**Expected output:**
```
✅ All services built successfully!
🐳 Starting observability stack...
 ✔ Container loki             Started
 ✔ Container promtail          Started
 ✔ Container grafana           Started
 ...
```

### Step 2: Verify Loki is running

```bash
# Check container status
docker ps | grep loki

# Check Loki health
curl http://localhost:3100/ready
```

**Expected response:** `ready`

### Step 3: Verify Promtail is collecting logs

```bash
# Check Promtail logs
docker logs promtail --tail 20

# You should see messages about discovering containers and sending logs
```

---

## 🔍 Accessing Loki

### Loki API Endpoints

```bash
# Check Loki health
curl http://localhost:3100/ready

# Query labels
curl -G -s "http://localhost:3100/loki/api/v1/labels" | jq

# Query label values (e.g., container names)
curl -G -s "http://localhost:3100/loki/api/v1/label/container/values" | jq
```

---

## 📊 Viewing Logs in Grafana

### Step 1: Access Grafana

1. Open browser: `http://localhost:3000`
2. Login: `admin/admin`

### Step 2: Verify Loki Datasource

1. Go to **Configuration** (⚙️) > **Data Sources**
2. Check that **Loki** is in the list
3. Click **Loki** > **Test** → Should show "Data source is working"

### Step 3: Explore Logs

1. Go to **Explore** (🧭)
2. Select **Loki** from datasource dropdown
3. You'll see the **Log browser** interface

### Step 4: Basic Log Query

**Query all logs from Order Service:**
```logql
{container="order-service"}
```

**Query all ERROR level logs:**
```logql
{level="ERROR"}
```

**Query logs from both services:**
```logql
{container=~"order-service|product-service"}
```

Click **Run query** to see results!

---

## 🔗 Log Correlation with Traces

### Method 1: From Logs → Traces

1. In **Explore** with **Loki** datasource
2. Query logs: `{container="order-service"} |= "Creating order"`
3. Find a log line with `[traceId/spanId]`
4. Click on the log line
5. Look for **Tempo** button/link (if trace_id is detected)
6. Click it to jump to the trace in Tempo!

### Method 2: From Traces → Logs

1. In **Explore** with **Tempo** datasource
2. Search and open a trace
3. Click on a span from `order-service` or `product-service`
4. Look for **Logs for this span** button
5. Click it → Automatically filtered logs from Loki!

### How It Works

Our logging pattern includes `[traceId/spanId]`:
```
2024-01-23 10:00:01 [http-nio-8081-exec-1] INFO [a1b2c3d4e5f6g7h8/1234567890abcdef] c.e.o.service.impl.OrderServiceImpl - Creating order
```

- **Tempo → Logs**: Uses the trace ID to filter Loki logs
- **Logs → Tempo**: Grafana detects trace ID pattern and creates a link to Tempo

---

## 📝 LogQL Queries

### Basic Queries

**All logs from a container:**
```logql
{container="order-service"}
```

**Filter by log level:**
```logql
{container="order-service", level="ERROR"}
```

**Search for specific text:**
```logql
{container="order-service"} |= "order"
```

**Exclude text:**
```logql
{container="order-service"} != "health"
```

**Regex search:**
```logql
{container="order-service"} |~ "productId=[0-9]+"
```

### Advanced Queries

**Logs with specific trace ID:**
```logql
{container="order-service"} |= "a1b2c3d4e5f6g7h8"
```

**Count logs by level:**
```logql
count_over_time({container="order-service"}[5m]) by (level)
```

**Rate of ERROR logs:**
```logql
rate({level="ERROR"}[5m])
```

**Parse and filter JSON fields:**
```logql
{container="order-service"} | json | productId="1"
```

### Query Operators

| Operator | Description | Example |
|----------|-------------|---------|
| `=` | Exact match | `{level="ERROR"}` |
| `!=` | Not equal | `{level!="DEBUG"}` |
| `=~` | Regex match | `{container=~".*-service"}` |
| `!~` | Regex not match | `{container!~"prometheus\|grafana"}` |
| `\|=` | Contains | `\|= "error"` |
| `!=` | Not contains | `!= "health"` |
| `\|~` | Regex filter | `\|~ "status=[45]\\d\\d"` |

---

## 🎯 Common Use Cases

### Use Case 1: Debug Failed Order Creation

**Goal:** Find all ERROR logs when creating orders

```logql
{container="order-service", level="ERROR"} |= "order"
```

**What to look for:**
- Error messages
- Stack traces
- Trace ID to investigate further

### Use Case 2: Monitor Product Not Found Errors

```logql
{container="order-service"} |= "Product not found"
```

### Use Case 3: Track All Requests for a Specific Product

```logql
{container=~"order-service|product-service"} |= "productId=1"
```

### Use Case 4: Find Slow Requests (with trace)

```logql
{container="order-service"} |= "Creating order" 
```

Then click on a log → Jump to trace → See duration!

### Use Case 5: Monitor Application Startup

```logql
{container="order-service"} |= "Started OrderServiceApplication"
```

### Use Case 6: Error Rate Over Time

```logql
sum(rate({level="ERROR"}[5m])) by (container)
```

**Visualization:** Switch to **Graph** view to see error rate chart

---

## 💡 Tips & Troubleshooting

### Tips

1. **Use Time Range**
   - Adjust time range in top-right (Last 1 hour, Last 5 minutes, etc.)
   - Narrow down time range for faster queries

2. **Combine Labels for Efficiency**
   ```logql
   {container="order-service", level="ERROR"}  # Good!
   {container="order-service"} | level="ERROR"  # Slower
   ```

3. **Use Live Tail**
   - Click **Live** button in top-right
   - See logs in real-time as they come in
   - Great for debugging active issues

4. **Save Useful Queries**
   - Star/bookmark queries you use frequently
   - Create dashboards with log panels

5. **Understand Label Cardinality**
   - Don't add high-cardinality labels (like user_id, request_id)
   - Keep labels to categorical data (container, level, etc.)

### Troubleshooting

**❌ Problem: No logs visible in Loki**

✅ **Solutions:**
```bash
# 1. Check Loki is running
docker ps | grep loki

# 2. Check Loki logs
docker logs loki

# 3. Check Promtail is collecting logs
docker logs promtail | grep -i "error"

# 4. Verify Promtail can reach services
docker exec promtail ls /var/lib/docker/containers

# 5. Test Loki API
curl http://localhost:3100/ready
```

**❌ Problem: Promtail not discovering containers**

✅ **Solutions:**
```bash
# Check Docker socket is mounted
docker inspect promtail | grep -A 5 "Mounts"

# Check Promtail configuration
cat config/promtail/promtail.yml

# Restart Promtail
docker-compose restart promtail
```

**❌ Problem: Logs not showing trace_id**

✅ **Solutions:**
- Verify application.yml has `[%X{traceId}/%X{spanId}]` in logging pattern
- Check if tracing is working (Part 3)
- Restart services after config change

**❌ Problem: Can't correlate logs with traces**

✅ **Solutions:**
```bash
# 1. Check Grafana datasource config has derivedFields
cat config/grafana/provisioning/datasources/datasources.yml

# 2. Verify Tempo datasource has tracesToLogsV2 config

# 3. Restart Grafana
docker-compose restart grafana
```

**❌ Problem: "Query timed out" error**

✅ **Solutions:**
- Use more specific labels: `{container="order-service"}` instead of `{}`
- Reduce time range
- Add filters: `|= "error"` to narrow results
- Check Loki resource limits

---

## 🎓 Understanding Log Aggregation

### Why Loki vs ELK Stack?

| Feature | Loki | ELK Stack |
|---------|------|-----------|
| **Storage** | Indexes only labels, stores logs as-is | Indexes full-text |
| **Cost** | Lower storage cost | Higher storage cost |
| **Setup** | Simpler, single binary | Complex (Elasticsearch, Logstash, Kibana) |
| **Query Speed** | Fast for label queries | Fast for full-text search |
| **Integration** | Native Grafana integration | Separate Kibana UI |
| **Best For** | Cloud-native, metrics-first | Full-text search, analytics |

**Our Choice:** Loki because:
- ✅ Perfect fit with Grafana, Prometheus, Tempo
- ✅ Lightweight and cost-effective
- ✅ Great for correlation (logs ↔ traces ↔ metrics)
- ✅ Cloud-native design

### Loki Architecture

```
[Microservices] → [Docker] → [Promtail] → [Loki] → [Grafana]
                                  ↓
                          Scrapes container logs
                          Adds labels (container, level, etc.)
                          Sends to Loki API
```

### How Promtail Works

1. **Discovery**: Connects to Docker socket, finds containers
2. **Filter**: Only scrape containers we care about (regex filter)
3. **Parse**: Extract structured data (level, trace_id, etc.)
4. **Label**: Add labels for efficient querying
5. **Ship**: Send logs to Loki via HTTP API

---

## 📚 Next Steps

After completing Part 4, you now understand:
- ✅ Log aggregation with Loki and Promtail
- ✅ LogQL queries for searching and filtering logs
- ✅ Correlation between Logs, Traces, and Metrics
- ✅ Debugging production issues using centralized logs
- ✅ The complete observability stack!

**You've completed all 4 parts! 🎉**

**The Three Pillars of Observability:**
1. ✅ **Metrics** (Prometheus + Grafana) - What is happening?
2. ✅ **Traces** (OpenTelemetry + Tempo) - Why is it happening?
3. ✅ **Logs** (Loki + Promtail) - What exactly happened?

---

## 📖 References

- [Grafana Loki Documentation](https://grafana.com/docs/loki/latest/)
- [LogQL Language](https://grafana.com/docs/loki/latest/logql/)
- [Promtail Configuration](https://grafana.com/docs/loki/latest/clients/promtail/)
- [Log Correlation Best Practices](https://grafana.com/blog/2021/04/13/how-to-use-grafana-loki-to-correlate-logs-traces-and-metrics/)
