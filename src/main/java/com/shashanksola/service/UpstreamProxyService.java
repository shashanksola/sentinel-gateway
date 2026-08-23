package com.shashanksola.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
public class UpstreamProxyService {

    private final String upstreamBackendUrl;
    private final HttpClient httpClient;

    public UpstreamProxyService(@Value("${upstream.backend.url:http://localhost:8081}") String upstreamBackendUrl) {
        this.upstreamBackendUrl = upstreamBackendUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    public void forwardRequest(HttpServletRequest incomingRequest, HttpServletResponse outgoingResponse) throws IOException {
        String targetUrl = upstreamBackendUrl + incomingRequest.getRequestURI();
        if (incomingRequest.getQueryString() != null) {
            targetUrl += "?" + incomingRequest.getQueryString();
        }

        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(URI.create(targetUrl))
                .timeout(Duration.ofSeconds(5));

        // Copy Method & Body
        String method = incomingRequest.getMethod().toUpperCase();
        if ("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method)) {
            byte[] bodyBytes = incomingRequest.getInputStream().readAllBytes();
            requestBuilder.method(method, HttpRequest.BodyPublishers.ofByteArray(bodyBytes));
        } else {
            requestBuilder.method(method, HttpRequest.BodyPublishers.noBody());
        }

        // Copy request headers
        incomingRequest.getHeaderNames().asIterator().forEachRemaining(headerName -> {
            if (!headerName.equalsIgnoreCase("host") && !headerName.equalsIgnoreCase("content-length")) {
                requestBuilder.header(headerName, incomingRequest.getHeader(headerName));
            }
        });

        try {
            HttpResponse<InputStream> upstreamResponse = httpClient.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofInputStream());

            // Copy response status
            outgoingResponse.setStatus(upstreamResponse.statusCode());

            // Copy response headers
            upstreamResponse.headers().map().forEach((headerName, values) -> {
                if (!headerName.equalsIgnoreCase("transfer-encoding")) {
                    for (String val : values) {
                        outgoingResponse.addHeader(headerName, val);
                    }
                }
            });

            // Copy response body
            try (InputStream in = upstreamResponse.body()) {
                in.transferTo(outgoingResponse.getOutputStream());
            }

        } catch (Exception e) {
            outgoingResponse.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
            outgoingResponse.setContentType("application/json");
            outgoingResponse.getWriter().write("{\"error\":\"Bad Gateway\",\"message\":\"Failed to communicate with upstream microservice at " + targetUrl + "\"}");
        }
    }
}
