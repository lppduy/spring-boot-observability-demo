#!/bin/bash

echo "======================================"
echo "Building Observability POC Services"
echo "======================================"

# Build Order Service
echo ""
echo "📦 Building Order Service JAR..."
cd services/order-service
mvn clean package -DskipTests -T 4 -q
if [ $? -eq 0 ]; then
    echo "✅ Order Service JAR built successfully"
else
    echo "❌ Order Service build failed"
    exit 1
fi
cd ../..

# Build Product Service
echo ""
echo "📦 Building Product Service JAR..."
cd services/product-service
mvn clean package -DskipTests -T 4 -q
if [ $? -eq 0 ]; then
    echo "✅ Product Service JAR built successfully"
else
    echo "❌ Product Service build failed"
    exit 1
fi
cd ../..

echo ""
echo "======================================"
echo "✅ All JARs built successfully!"
echo "======================================"
echo ""
echo "Next steps:"
echo "  1. Build Docker images: docker-compose build"
echo "  2. Start services: docker-compose up -d"
echo "  3. Or combined: docker-compose up -d --build"
echo ""
