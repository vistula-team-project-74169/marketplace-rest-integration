package com.vistula.marketplace;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * REST API and web page tests. The partner URL points to a port where nothing listens,
 * which also proves that local features keep working when the partner is down.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:rest-tests;DB_CLOSE_DELAY=-1",
        "partner.base-url=http://localhost:1",
        "partner.connect-timeout=1s",
        "partner.read-timeout=1s"
})
@AutoConfigureMockMvc
class ProductRestControllerTests {

    private static final String VALID = """
            {"name":"Test Product","description":"Created by a test","category":"Test",
             "price":12.50,"currency":"PLN","stock":3}
            """;

    @Autowired
    private MockMvc mvc;

    @Test
    void listReturnsSeededProducts() throws Exception {
        mvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))))
                .andExpect(jsonPath("$[0].name").exists())
                .andExpect(jsonPath("$[0].price").isNumber())
                .andExpect(jsonPath("$[0].currency", is("PLN")));
    }

    @Test
    void fullCrudCycle() throws Exception {
        MvcResult created = mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/products/")))
                .andExpect(jsonPath("$.name", is("Test Product")))
                .andReturn();
        String location = created.getResponse().getHeader("Location");
        String id = location.substring(location.lastIndexOf('/') + 1);

        mvc.perform(get("/api/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock", is(3)));

        mvc.perform(put("/api/products/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(VALID.replace("\"stock\":3", "\"stock\":7")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock", is(7)));

        mvc.perform(delete("/api/products/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/products/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void filterByName() throws Exception {
        mvc.perform(get("/api/products").param("name", "mouse"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name", containsString("Mouse")));
    }

    @Test
    void invalidProductReturns400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"price\":-1,\"currency\":\"zl\",\"stock\":-2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists())
                .andExpect(jsonPath("$.fieldErrors.currency").exists())
                .andExpect(jsonPath("$.fieldErrors.stock").exists());
    }

    @Test
    void unknownProductReturns404Json() throws Exception {
        mvc.perform(get("/api/products/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Product with id 999999 not found")));
    }

    @Test
    void externalEndpointReportsUnavailablePartnerWithout500() throws Exception {
        mvc.perform(get("/api/external-products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available", is(false)))
                .andExpect(jsonPath("$.products", hasSize(0)));
    }

    @Test
    void homePageWorksWhenPartnerIsDown() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Our products")))
                .andExpect(content().string(containsString("External supplier products")))
                .andExpect(content().string(containsString("Partner unavailable")))
                .andExpect(content().string(containsString("Wireless Mouse")));
    }

    @Test
    void infoEndpoint() throws Exception {
        mvc.perform(get("/api/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId", is("74169")));
    }
}
