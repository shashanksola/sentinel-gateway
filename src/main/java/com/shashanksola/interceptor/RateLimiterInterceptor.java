package com.shashanksola.interceptor;

import com.shashanksola.model.RateLimitEvent;
import com.shashanksola.model.RateLimiterResult;
import com.shashanksola.service.RateLimitTelemetryService;
import com.shashanksola.service.RateLimiterManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

@Component
public class RateLimiterInterceptor implements HandlerInterceptor {
    private final RateLimiterManager rateLimiterManager;
    private final RateLimitTelemetryService telemetryService;

    public RateLimiterInterceptor(RateLimiterManager rateLimiterManager, RateLimitTelemetryService telemetryService) {
        this.rateLimiterManager = rateLimiterManager;
        this.telemetryService = telemetryService;
    }

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, HttpServletResponse response, @NonNull Object handler) throws Exception {
        String clientKey = resolveClientKey(request);

        // 1. Tier-1 Evaluation: Per-Client Limit (IP or API Key)
        RateLimiterResult<?> clientResult = rateLimiterManager.allowRequest(clientKey);

        if (!clientResult.isAllowed()) {
            populateHeaders(response, clientResult);
            publishTelemetry(request, clientKey, clientResult);
            handleRateLimitExceeded(response, clientResult);
            return false;
        }

        // 2. Tier-2 Evaluation: Global System Capacity Limit across ALL users
        RateLimiterResult<?> globalResult = rateLimiterManager.allowRequest("GLOBAL");

        if (!globalResult.isAllowed()) {
            populateHeaders(response, globalResult);
            publishTelemetry(request, "GLOBAL", globalResult);
            handleRateLimitExceeded(response, globalResult);
            return false;
        }

        // Both Per-Client & Global checks passed!
        populateHeaders(response, clientResult);
        publishTelemetry(request, clientKey, clientResult);
        return true;
    }

    private void populateHeaders(HttpServletResponse response, RateLimiterResult<?> result) {
        response.setHeader("X-RateLimit-Limit", String.valueOf(result.getLimit()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(Math.max(0, result.getRemainingTokens())));
        if (result.getResetTimestamp() != null) {
            response.setHeader("X-RateLimit-Reset", String.valueOf(result.getResetTimestamp()));
        }
        response.setHeader("X-RateLimit-Algorithm", rateLimiterManager.getActiveAlgorithm().name());
    }

    private void publishTelemetry(HttpServletRequest request, String clientKey, RateLimiterResult<?> result) {
        telemetryService.publish(new RateLimitEvent(
                clientKey,
                rateLimiterManager.getActiveAlgorithm().name(),
                result.isAllowed(),
                result.getRemainingTokens(),
                result.getLimit(),
                result.getRetryAfterSeconds() != null ? result.getRetryAfterSeconds() : 0L,
                result.getResetTimestamp(),
                request.getRequestURI()
        ));
    }

    private String resolveClientKey(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void handleRateLimitExceeded(HttpServletResponse response, RateLimiterResult<?> result) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        if (result.getRetryAfterSeconds() != null) {
            response.setHeader("Retry-After", String.valueOf(result.getRetryAfterSeconds()));
        }
        String jsonPayload = String.format(
                "{\"error\":\"Too Many Requests\",\"algorithm\":\"%s\",\"retryAfterSeconds\":%d}",
                rateLimiterManager.getActiveAlgorithm().name(),
                result.getRetryAfterSeconds()
        );
        response.getWriter().write(jsonPayload);
    }
}
