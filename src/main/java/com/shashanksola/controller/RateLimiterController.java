package com.shashanksola.controller;

import com.shashanksola.model.RateLimiterAlgorithm;
import com.shashanksola.service.RateLimitTelemetryService;
import com.shashanksola.service.RateLimiterManager;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("api/v1/rate-limiter")
public class RateLimiterController {
    private final RateLimiterManager rateLimiterManager;
    private final RateLimitTelemetryService telemetryService;

    public RateLimiterController(RateLimiterManager rateLimiterManager, RateLimitTelemetryService telemetryService) {
        this.rateLimiterManager = rateLimiterManager;
        this.telemetryService = telemetryService;
    }

    @GetMapping("/algorithm")
    public Map<String, Object> getActiveAlgorithm() {
        return Map.of(
                "activeAlgorithm", rateLimiterManager.getActiveAlgorithm(),
                "availableAlgorithms", RateLimiterAlgorithm.values()
        );
    }

    @PostMapping("/algorithm/{algorithm}")
    public Map<String, String> setAlgorithm(@PathVariable RateLimiterAlgorithm algorithm) {
        rateLimiterManager.setActiveAlgorithm(algorithm);
        return Map.of(
                "message", "Rate limiter algorithm updated successfully",
                "activeAlgorithm", algorithm.name()
        );
    }

    @GetMapping("/dashboard")
    public Map<String, Object> getDashboardTelemetry() {
        return Map.of(
                "activeAlgorithm", rateLimiterManager.getActiveAlgorithm(),
                "availableAlgorithms", RateLimiterAlgorithm.values(),
                "metrics", telemetryService.getMetricsSummary()
        );
    }
    // Real-time SSE Stream for Dashboard UI
    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamEvents() {
        return telemetryService.subscribe();
    }
}
