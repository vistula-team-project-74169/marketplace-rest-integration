package com.vistula.marketplace.external;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The partner may use a slightly different JSON format - the reader should cope with it. */
class PartnerJsonParsingTests {

    @Test
    void readsAgreedContract() {
        List<ExternalProduct> products = PartnerApiClient.parse(List.of(Map.of(
                "id", 1, "name", "Chair", "price", 99.9, "currency", "PLN", "stock", 4)));
        assertEquals("Chair", products.getFirst().name());
        assertEquals(new BigDecimal("99.9"), products.getFirst().price());
        assertEquals(4, products.getFirst().stock());
    }

    @Test
    void readsWrappedArrayAndAlternativeNames() {
        List<ExternalProduct> products = PartnerApiClient.parse(Map.of("content", List.of(Map.of(
                "id", "a-1", "title", "Lamp", "price", "15.00", "quantity", "2"))));
        assertEquals("Lamp", products.getFirst().name());
        assertEquals(new BigDecimal("15.00"), products.getFirst().price());
        assertEquals(2, products.getFirst().stock());
    }

    @Test
    void rejectsNonListPayload() {
        assertThrows(IllegalArgumentException.class, () -> PartnerApiClient.parse(Map.of("error", "x")));
    }
}
