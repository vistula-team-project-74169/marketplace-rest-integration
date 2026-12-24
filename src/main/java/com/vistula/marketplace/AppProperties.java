package com.vistula.marketplace;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Information about this application (prefix "app" in application.properties).
 *
 * @param studentId   my student ID
 * @param name        application name shown in the web interface and in /api/info
 * @param version     application version
 * @param githubUrl   link to my GitHub repository
 * @param seed        which sample data set to load on an empty database: "marketplace" or "supplier"
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(String studentId, String name, String version, String githubUrl, String seed) {
}
