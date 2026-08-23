package com.shashanksola.controller;

import com.shashanksola.service.UpstreamProxyService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
public class GatewayProxyController {

    private final UpstreamProxyService proxyService;

    public GatewayProxyController(UpstreamProxyService proxyService) {
        this.proxyService = proxyService;
    }

    // Catch-all route for proxying API calls to upstream backend microservices
    @RequestMapping({"/api/v1/orders/**", "/api/v1/login/**", "/api/v1/products/**", "/hello"})
    public void proxyRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
        proxyService.forwardRequest(request, response);
    }
}
