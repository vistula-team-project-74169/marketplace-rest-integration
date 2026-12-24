package com.vistula.marketplace;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Before a partner exists, the app must run normally and say so plainly (no error). */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:no-partner;DB_CLOSE_DELAY=-1",
        "partner.base-url="
})
@AutoConfigureMockMvc
class NoPartnerConfiguredTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void homePageShowsNeutralNoPartnerState() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Wireless Mouse")))
                .andExpect(content().string(containsString("No partner connected yet")))
                .andExpect(content().string(not(containsString("Partner unavailable"))));
    }

    @Test
    void externalEndpointReportsNotConfigured() throws Exception {
        mvc.perform(get("/api/external-products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available", is(false)))
                .andExpect(jsonPath("$.source").doesNotExist());
    }
}
