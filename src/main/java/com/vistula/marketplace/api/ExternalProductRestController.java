package com.vistula.marketplace.api;

import com.vistula.marketplace.external.ExternalProductsResult;
import com.vistula.marketplace.external.PartnerApiClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Shows, as JSON, what our backend currently receives from the partner API.
 * Always answers 200: partner availability is reported in the "available" field.
 * (The partner must NOT consume this endpoint - it should use /api/products.)
 */
@RestController
public class ExternalProductRestController {

    private final PartnerApiClient partnerApiClient;

    public ExternalProductRestController(PartnerApiClient partnerApiClient) {
        this.partnerApiClient = partnerApiClient;
    }

    @GetMapping("/api/external-products")
    public ExternalProductsResult externalProducts() {
        return partnerApiClient.fetchProducts();
    }
}
