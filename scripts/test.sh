#!/bin/bash

echo "======================================"
echo "Testing Observability POC - Part 1"
echo "======================================"

BASE_ORDER_URL="http://localhost:8081"
BASE_PRODUCT_URL="http://localhost:8082"

echo ""
echo "🧪 Test 1: List all products"
curl -s "$BASE_PRODUCT_URL/api/v1/products" | jq '.' || echo "Failed"

echo ""
echo "🧪 Test 2: Get specific product (id=1)"
curl -s "$BASE_PRODUCT_URL/api/v1/products/1" | jq '.' || echo "Failed"

echo ""
echo "🧪 Test 3: Create a new order"
ORDER_RESPONSE=$(curl -s -X POST "$BASE_ORDER_URL/api/v1/orders" \
  -H "Content-Type: application/json" \
  -d '{"productId": 1, "quantity": 2}')
echo "$ORDER_RESPONSE" | jq '.' || echo "Failed"

ORDER_ID=$(echo "$ORDER_RESPONSE" | jq -r '.id')

echo ""
echo "🧪 Test 4: Get created order (id=$ORDER_ID)"
curl -s "$BASE_ORDER_URL/api/v1/orders/$ORDER_ID" | jq '.' || echo "Failed"

echo ""
echo "🧪 Test 5: List all orders"
curl -s "$BASE_ORDER_URL/api/v1/orders" | jq '.' || echo "Failed"

echo ""
echo "🧪 Test 6: Create order with invalid product"
curl -s -X POST "$BASE_ORDER_URL/api/v1/orders" \
  -H "Content-Type: application/json" \
  -d '{"productId": 999, "quantity": 1}' | jq '.' || echo "Expected to fail ✓"

echo ""
echo "======================================"
echo "✅ Tests completed!"
echo "======================================"
