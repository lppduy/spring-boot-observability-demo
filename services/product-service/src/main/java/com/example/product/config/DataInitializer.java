package com.example.product.config;

import com.example.product.entity.Product;
import com.example.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;

    @Override
    public void run(String... args) {
        log.info("Initializing sample product data...");

        Product laptop = Product.builder()
                .name("Laptop")
                .price(1299.99)
                .stock(50)
                .build();

        Product mouse = Product.builder()
                .name("Mouse")
                .price(29.99)
                .stock(200)
                .build();

        Product keyboard = Product.builder()
                .name("Keyboard")
                .price(79.99)
                .stock(150)
                .build();

        Product monitor = Product.builder()
                .name("Monitor")
                .price(399.99)
                .stock(75)
                .build();

        productRepository.saveAll(Arrays.asList(laptop, mouse, keyboard, monitor));
        
        log.info("Sample data initialized: {} products created", 
                productRepository.count());
    }
}
