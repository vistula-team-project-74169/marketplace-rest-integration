package com.vistula.marketplace.external;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Where the partner application lives (prefix "partner" in application.properties).
 * Every value can be overridden with an environment variable, e.g. PARTNER_BASE_URL.
 *
 * @param name           partner application name shown in the web interface
 * @param studentId      partner's student ID
 * @param baseUrl        base URL of the partner backend, e.g. https://partner-app.onrender.com
 * @param productsPath   path of the partner endpoint that returns its local products
 * @param appUrl         public link to the partner web interface (shown in the footer)
 * @param githubUrl      link to the partner GitHub repository
 * @param connectTimeout how long to wait for a TCP connection
 * @param readTimeout    how long to wait for the response
 */
@ConfigurationProperties(prefix = "partner")
public record PartnerProperties(
        @DefaultValue("Partner supplier") String name,
        String studentId,
        String baseUrl,
        @DefaultValue("/api/products") String productsPath,
        String appUrl,
        String githubUrl,
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("10s") Duration readTimeout) {
}
