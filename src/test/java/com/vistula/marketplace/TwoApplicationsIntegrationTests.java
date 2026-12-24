package com.vistula.marketplace;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Starts TWO real instances of the application on random ports, each configured as the other's partner,
 * and checks the integration in both directions over real HTTP - then stops one and checks the other survives.
 */
class TwoApplicationsIntegrationTests {

    private static ConfigurableApplicationContext appA;
    private static ConfigurableApplicationContext appB;
    private static int portA;
    private static int portB;

    @BeforeAll
    static void startBoth() {
        portA = freePort();
        portB = freePort();
        appA = start("a", portA, portB, "marketplace");
        appB = start("b", portB, portA, "supplier");
    }

    @AfterAll
    static void stopAll() {
        if (appA != null && appA.isActive()) appA.close();
        if (appB != null && appB.isActive()) appB.close();
    }

    @Test
    @SuppressWarnings("unchecked")
    void integrationWorksInBothDirectionsAndSurvivesPartnerOutage() {
        RestClient http = RestClient.create();

        Map<String, Object> aSeesB = http.get().uri("http://localhost:" + portA + "/api/external-products").retrieve().body(Map.class);
        assertEquals(true, aSeesB.get("available"));
        List<Map<String, Object>> productsOfB = (List<Map<String, Object>>) aSeesB.get("products");
        assertTrue(productsOfB.stream().anyMatch(p -> "Office Chair".equals(p.get("name"))), "A shows B's products");

        Map<String, Object> bSeesA = http.get().uri("http://localhost:" + portB + "/api/external-products").retrieve().body(Map.class);
        assertEquals(true, bSeesA.get("available"));
        List<Map<String, Object>> productsOfA = (List<Map<String, Object>>) bSeesA.get("products");
        assertTrue(productsOfA.stream().anyMatch(p -> "Wireless Mouse".equals(p.get("name"))), "B shows A's products");

        // /api/products returns only local data -> no recursion
        List<Map<String, Object>> localA = http.get().uri("http://localhost:" + portA + "/api/products").retrieve().body(List.class);
        assertFalse(localA.stream().anyMatch(p -> "Office Chair".equals(p.get("name"))));

        // partner goes down: A keeps working and shows the last copy of B's data
        appB.close();
        Map<String, Object> afterOutage = http.get().uri("http://localhost:" + portA + "/api/external-products").retrieve().body(Map.class);
        assertEquals(false, afterOutage.get("available"));
        assertEquals(true, afterOutage.get("stale"));
        String page = http.get().uri("http://localhost:" + portA + "/").retrieve().body(String.class);
        assertTrue(page.contains("Partner unavailable"));
        assertTrue(page.contains("Wireless Mouse"));
    }

    private static ConfigurableApplicationContext start(String name, int port, int partnerPort, String seed) {
        return new SpringApplication(MarketplaceApplication.class).run(
                "--server.port=" + port,
                "--spring.datasource.url=jdbc:h2:mem:two-apps-" + name + ";DB_CLOSE_DELAY=-1",
                "--app.seed=" + seed,
                "--partner.base-url=http://localhost:" + partnerPort,
                "--partner.connect-timeout=2s",
                "--partner.read-timeout=5s",
                "--spring.jmx.enabled=false");
    }

    private static int freePort() {
        try (java.net.ServerSocket s = new java.net.ServerSocket(0)) {
            return s.getLocalPort();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
