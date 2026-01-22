#!/bin/bash

# Usage: ./scripts/start.sh [--rebuild]

REBUILD=false
if [[ "$1" == "--rebuild" ]]; then
    REBUILD=true
fi

echo "======================================"
echo "Starting Observability POC"
echo "======================================"

# Check if Docker is running
if ! docker info > /dev/null 2>&1; then
    echo "❌ Docker is not running. Please start Docker first."
    exit 1
fi

# Rebuild if requested
if [ "$REBUILD" = true ]; then
    echo ""
    echo "📦 Rebuilding JARs..."
    cd services/order-service && mvn package -DskipTests -T 4 -q && cd ../..
    cd services/product-service && mvn package -DskipTests -T 4 -q && cd ../..
    
    echo "🐋 Rebuilding Docker images..."
    docker-compose build --parallel
fi

echo ""
echo "🚀 Starting services..."
docker-compose up -d

echo ""
echo "⏳ Waiting for services to be healthy..."
sleep 10

# Check service health
echo ""
echo "🔍 Checking service health..."

ORDER_HEALTH=$(curl -s http://localhost:8081/actuator/health 2>/dev/null | grep -o '"status":"UP"' || echo "DOWN")
PRODUCT_HEALTH=$(curl -s http://localhost:8082/actuator/health 2>/dev/null | grep -o '"status":"UP"' || echo "DOWN")

if [[ $ORDER_HEALTH == *"UP"* ]]; then
    echo "✅ Order Service is UP"
else
    echo "❌ Order Service is DOWN"
fi

if [[ $PRODUCT_HEALTH == *"UP"* ]]; then
    echo "✅ Product Service is UP"
else
    echo "❌ Product Service is DOWN"
fi

echo ""
echo "======================================"
echo "Services are running!"
echo "======================================"
echo ""
echo "📍 Service URLs:"
echo "  - Order Service:   http://localhost:8081/api/v1/orders"
echo "  - Product Service: http://localhost:8082/api/v1/products"
echo ""
echo "🧪 Run tests: ./scripts/test.sh"
echo "📝 View logs: docker-compose logs -f"
echo ""
