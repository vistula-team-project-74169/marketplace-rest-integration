package com.vistula.marketplace.product;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * JSON representation of a product returned by the REST API (the shared API contract).
 */
public record ProductResponse(
        Long id,
        String name,
        String description,
        String category,
        BigDecimal price,
        String currency,
        Integer stock,
        Instant updatedAt) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getCategory(),
                p.getPrice(), p.getCurrency(), p.getStock(), p.getUpdatedAt());
    }
}
