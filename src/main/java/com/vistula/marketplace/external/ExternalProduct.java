package com.vistula.marketplace.external;

import java.math.BigDecimal;

/**
 * A product received from the partner application's REST API. It is never stored in our database.
 */
public record ExternalProduct(
        String id,
        String name,
        String description,
        String category,
        BigDecimal price,
        String currency,
        Integer stock) {
}
