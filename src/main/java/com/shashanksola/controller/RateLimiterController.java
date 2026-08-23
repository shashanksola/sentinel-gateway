package com.shashanksola.controller;

import com.shashanksola.model.RateLimiterAlgorithm;
import com.shashanksola.service.RateLimiterManager;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("api/v1/rate-limiter")
public class RateLimiterController {
    private final RateLimiterManager rateLimiterManager;

    public RateLimiterController(RateLimiterManager rateLimiterManager) {
        this.rateLimiterManager = rateLimiterManager;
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
}
