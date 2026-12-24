package com.vistula.marketplace.product;

import com.vistula.marketplace.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Inserts a few sample products when the database is empty (first start).
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final ProductRepository repository;
    private final AppProperties app;

    public DataSeeder(ProductRepository repository, AppProperties app) {
        this.repository = repository;
        this.app = app;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }
        List<Product> samples = "supplier".equalsIgnoreCase(app.seed()) ? supplierProducts() : marketplaceProducts();
        repository.saveAll(samples);
        log.info("Database was empty - inserted {} sample products", samples.size());
    }

    private static List<Product> marketplaceProducts() {
        return List.of(
                new Product("Wireless Mouse", "Ergonomic 2.4 GHz mouse with silent clicks", "Electronics", new BigDecimal("79.99"), "PLN", 25),
                new Product("Mechanical Keyboard", "Tenkeyless keyboard with brown switches", "Electronics", new BigDecimal("349.00"), "PLN", 10),
                new Product("Laptop Stand", "Adjustable aluminium stand for 11-17\" laptops", "Accessories", new BigDecimal("129.50"), "PLN", 15),
                new Product("USB-C Hub", "7-in-1 hub: HDMI, 3x USB-A, SD, microSD, PD", "Electronics", new BigDecimal("159.00"), "PLN", 30),
                new Product("Notebook A5", "Dotted notebook, 120 pages", "Stationery", new BigDecimal("24.90"), "PLN", 100));
    }

    private static List<Product> supplierProducts() {
        return List.of(
                new Product("Office Chair", "Mesh chair with lumbar support", "Furniture", new BigDecimal("599.00"), "PLN", 8),
                new Product("Desk Lamp", "LED lamp with 5 brightness levels", "Lighting", new BigDecimal("119.00"), "PLN", 20),
                new Product("Monitor 27\"", "27-inch IPS monitor, 1440p", "Electronics", new BigDecimal("1099.00"), "PLN", 5));
    }
}
