package com.example.product.service.impl;

import com.example.product.dto.ProductRequest;
import com.example.product.dto.ProductResponse;
import com.example.product.entity.Product;
import com.example.product.repository.ProductRepository;
import com.example.product.service.IProductService;
import io.micrometer.core.annotation.Timed;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ProductServiceImpl implements IProductService {

    private final ProductRepository productRepository;
    private final Counter productViewCounter;
    private final ObservationRegistry observationRegistry;

    public ProductServiceImpl(ProductRepository productRepository, 
                             MeterRegistry meterRegistry,
                             ObservationRegistry observationRegistry) {
        this.productRepository = productRepository;
        this.observationRegistry = observationRegistry;
        this.productViewCounter = Counter.builder("products.viewed")
                .description("Total number of product views")
                .register(meterRegistry);
    }

    @Override
    @Transactional
    @Timed(value = "products.create", description = "Time taken to create product")
    public ProductResponse createProduct(ProductRequest request) {
        log.info("Creating product: name={}, price={}, stock={}", 
                request.getName(), request.getPrice(), request.getStock());

        Product product = Product.builder()
                .name(request.getName())
                .price(request.getPrice())
                .stock(request.getStock())
                .build();

        product = productRepository.save(product);
        log.info("Product created successfully with id={}", product.getId());

        return mapToResponse(product);
    }

    @Override
    @Timed(value = "products.get", description = "Time taken to get product")
    public ProductResponse getProduct(Long id) {
        log.info("Fetching product with id={}", id);
        
        // Increment view counter
        productViewCounter.increment();
        
        return Observation.createNotStarted("product.fetch-from-db", observationRegistry)
                .lowCardinalityKeyValue("productId", id.toString())
                .observe(() -> {
                    // Simulate some processing time (for tracing demo)
                    try {
                        Thread.sleep(50);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    
                    Product product = productRepository.findById(id)
                            .orElseThrow(() -> {
                                log.error("Product not found with id={}", id);
                                return new RuntimeException("Product not found: " + id);
                            });
                    
                    log.debug("Found product: {}", product.getName());
                    return mapToResponse(product);
                });
    }

    @Override
    @Timed(value = "products.list", description = "Time taken to list all products")
    public List<ProductResponse> getAllProducts() {
        log.info("Fetching all products");
        return productRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private ProductResponse mapToResponse(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .price(product.getPrice())
                .stock(product.getStock())
                .createdAt(product.getCreatedAt())
                .build();
    }
}
