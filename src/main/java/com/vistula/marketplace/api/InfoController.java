package com.vistula.marketplace.api;

import com.vistula.marketplace.AppProperties;
import com.vistula.marketplace.external.PartnerProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class InfoController {

    private final AppProperties app;
    private final PartnerProperties partner;

    public InfoController(AppProperties app, PartnerProperties partner) {
        this.app = app;
        this.partner = partner;
    }

    @GetMapping("/api/info")
    public Map<String, Object> info() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("studentId", app.studentId());
        body.put("application", app.name());
        body.put("version", app.version());
        body.put("productsEndpoint", "/api/products");
        Map<String, Object> partnerInfo = new LinkedHashMap<>();
        partnerInfo.put("studentId", partner.studentId());
        partnerInfo.put("name", partner.name());
        partnerInfo.put("baseUrl", partner.baseUrl());
        body.put("partner", partnerInfo);
        return body;
    }
}
