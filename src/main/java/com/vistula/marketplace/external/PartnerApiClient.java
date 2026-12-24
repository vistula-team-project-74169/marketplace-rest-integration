package com.vistula.marketplace.external;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Calls the partner application's REST API from OUR backend (the browser never talks to the partner).
 *
 * <p>Failures never propagate: if the partner is down, slow or returns rubbish, the caller gets an
 * {@link ExternalProductsResult} with {@code available=false} and the last good copy of the data (if any),
 * so the local part of the application keeps working.</p>
 *
 * <p>The JSON reader is deliberately lenient so small differences in the partner's format do not break
 * the integration: it accepts a plain array or an object wrapping the array ("products", "data",
 * "content", "items"), and common alternative field names ("title", "quantity", ...).</p>
 */
@Component
public class PartnerApiClient {

    private static final Logger log = LoggerFactory.getLogger(PartnerApiClient.class);

    private final PartnerProperties partner;
    private final RestClient restClient;
    private final AtomicReference<ExternalProductsResult> lastSuccess = new AtomicReference<>();

    public PartnerApiClient(PartnerProperties partner) {
        this.partner = partner;
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(partner.connectTimeout())
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(partner.readTimeout());
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    public ExternalProductsResult fetchProducts() {
        if (!StringUtils.hasText(partner.baseUrl())) {
            return new ExternalProductsResult(false, false, List.of(),
                    "The partner API URL is not set (PARTNER_BASE_URL).", null, null);
        }
        String url = stripTrailingSlash(partner.baseUrl()) + partner.productsPath();
        try {
            Object body = restClient.get()
                    .uri(url)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(Object.class);
            List<ExternalProduct> products = parse(body);
            ExternalProductsResult result = new ExternalProductsResult(true, false, products,
                    "Loaded " + products.size() + " products from the partner API.", url, Instant.now());
            lastSuccess.set(result);
            return result;
        } catch (RestClientResponseException e) {
            return failure(url, "Partner API answered with HTTP " + e.getStatusCode().value() + ".", e);
        } catch (ResourceAccessException e) {
            return failure(url, "Partner API is unreachable or did not answer in time.", e);
        } catch (RuntimeException e) {
            return failure(url, "Partner API returned data in an unexpected format.", e);
        }
    }

    private ExternalProductsResult failure(String url, String reason, Exception e) {
        log.warn("Calling partner API {} failed: {} ({})", url, reason, e.getMessage());
        ExternalProductsResult cached = lastSuccess.get();
        if (cached != null) {
            return new ExternalProductsResult(false, true, cached.products(),
                    reason + " Showing the last copy received.", url, cached.fetchedAt());
        }
        return new ExternalProductsResult(false, false, List.of(), reason, url, null);
    }

    // ---------------------------------------------------------------- lenient JSON mapping

    static List<ExternalProduct> parse(Object body) {
        Collection<?> items = extractList(body);
        List<ExternalProduct> products = new ArrayList<>();
        for (Object item : items) {
            if (item instanceof Map<?, ?> map) {
                products.add(new ExternalProduct(
                        text(map, "id", "productId", "uuid"),
                        text(map, "name", "title", "productName"),
                        text(map, "description", "details"),
                        text(map, "category", "type"),
                        decimal(map, "price", "unitPrice", "cost"),
                        text(map, "currency"),
                        integer(map, "stock", "quantity", "stockQuantity", "available", "amount")));
            }
        }
        return products;
    }

    private static Collection<?> extractList(Object body) {
        if (body instanceof Collection<?> list) {
            return list;
        }
        if (body instanceof Map<?, ?> map) {
            for (String key : List.of("products", "data", "content", "items", "results")) {
                if (map.get(key) instanceof Collection<?> list) {
                    return list;
                }
            }
        }
        throw new IllegalArgumentException("Expected a JSON array of products");
    }

    private static Object first(Map<?, ?> map, String... keys) {
        for (String key : keys) {
            Object value = map.get(key);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static String text(Map<?, ?> map, String... keys) {
        Object value = first(map, keys);
        return value == null ? null : value.toString();
    }

    private static BigDecimal decimal(Map<?, ?> map, String... keys) {
        Object value = first(map, keys);
        if (value instanceof Number n) {
            return new BigDecimal(n.toString());
        }
        if (value instanceof String s && !s.isBlank()) {
            try {
                return new BigDecimal(s.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static Integer integer(Map<?, ?> map, String... keys) {
        Object value = first(map, keys);
        if (value instanceof Number n) {
            return n.intValue();
        }
        if (value instanceof String s && !s.isBlank()) {
            try {
                return Integer.valueOf(s.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
