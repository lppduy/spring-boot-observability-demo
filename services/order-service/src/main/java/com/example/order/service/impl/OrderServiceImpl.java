package com.example.order.service.impl;

import com.example.order.client.ProductClient;
import com.example.order.dto.OrderRequest;
import com.example.order.dto.OrderResponse;
import com.example.order.dto.ProductDTO;
import com.example.order.entity.Order;
import com.example.order.repository.OrderRepository;
import com.example.order.service.IOrderService;
import io.micrometer.core.annotation.Timed;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class OrderServiceImpl implements IOrderService {

    private final OrderRepository orderRepository;
    private final ProductClient productClient;
    private final Counter orderCreatedCounter;
    private final Counter orderFailedCounter;

    public OrderServiceImpl(OrderRepository orderRepository, 
                           ProductClient productClient,
                           MeterRegistry meterRegistry) {
        this.orderRepository = orderRepository;
        this.productClient = productClient;
        this.orderCreatedCounter = Counter.builder("orders.created")
                .description("Total number of orders created")
                .tag("status", "success")
                .register(meterRegistry);
        this.orderFailedCounter = Counter.builder("orders.created")
                .description("Total number of orders failed")
                .tag("status", "failed")
                .register(meterRegistry);
    }

    @Override
    @Transactional
    @Timed(value = "orders.create", description = "Time taken to create order")
    public OrderResponse createOrder(OrderRequest request) {
        log.info("Creating order for productId={}, quantity={}", 
                request.getProductId(), request.getQuantity());

        // Call Product Service to get product details
        ProductDTO product;
        try {
            product = productClient.getProduct(request.getProductId());
            log.info("Retrieved product: {}", product.getName());
        } catch (Exception e) {
            log.error("Failed to retrieve product with id={}", request.getProductId(), e);
            orderFailedCounter.increment();
            throw new RuntimeException("Product not found: " + request.getProductId());
        }

        // Validate stock
        if (product.getStock() < request.getQuantity()) {
            log.warn("Insufficient stock for productId={}. Available={}, Requested={}", 
                    product.getId(), product.getStock(), request.getQuantity());
            orderFailedCounter.increment();
            throw new RuntimeException("Insufficient stock");
        }

        // Calculate total price
        double totalPrice = product.getPrice() * request.getQuantity();

        // Create order
        Order order = Order.builder()
                .productId(product.getId())
                .productName(product.getName())
                .quantity(request.getQuantity())
                .totalPrice(totalPrice)
                .status("CREATED")
                .build();

        order = orderRepository.save(order);
        log.info("Order created successfully with id={}", order.getId());

        // Increment success counter
        orderCreatedCounter.increment();

        return mapToResponse(order);
    }

    @Override
    @Timed(value = "orders.get", description = "Time taken to get order")
    public OrderResponse getOrder(Long id) {
        log.info("Fetching order with id={}", id);
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("Order not found with id={}", id);
                    return new RuntimeException("Order not found: " + id);
                });
        return mapToResponse(order);
    }

    @Override
    @Timed(value = "orders.list", description = "Time taken to list all orders")
    public List<OrderResponse> getAllOrders() {
        log.info("Fetching all orders");
        return orderRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private OrderResponse mapToResponse(Order order) {
        return OrderResponse.builder()
                .id(order.getId())
                .productId(order.getProductId())
                .productName(order.getProductName())
                .quantity(order.getQuantity())
                .totalPrice(order.getTotalPrice())
                .status(order.getStatus())
                .createdAt(order.getCreatedAt())
                .build();
    }
}
