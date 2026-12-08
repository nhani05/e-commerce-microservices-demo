package com.techie.microservices.product.config;

import com.techie.microservices.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class ProductDataInitializer implements CommandLineRunner {

    private final ProductService productService;

    @Override
    public void run(String... args) {
        try {
            var seeded = productService.seedSampleCatalog();
            log.info("Product catalog ready with {} phone models", seeded.size());
        } catch (Exception ex) {
            log.warn("Skipped initial product catalog seeding: {}", ex.getMessage());
        }
    }
}
