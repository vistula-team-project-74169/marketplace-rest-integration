package com.vistula.marketplace.external;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Outcome of one attempt to read the partner's products.
 *
 * @param available  true if the partner API answered successfully just now
 * @param stale      true if {@code products} is the last good copy kept from an earlier call
 * @param products   products to display (may be empty)
 * @param message    human readable status, e.g. why the partner is unavailable
 * @param source     URL that was called
 * @param fetchedAt  when {@code products} were received from the partner
 */
public record ExternalProductsResult(
        boolean available,
        boolean stale,
        List<ExternalProduct> products,
        String message,
        String source,
        Instant fetchedAt) {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'").withZone(ZoneOffset.UTC);

    /** fetchedAt as readable text for the web page. */
    public String fetchedAtText() {
        return fetchedAt == null ? "" : FORMAT.format(fetchedAt);
    }
}
