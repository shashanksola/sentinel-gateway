package com.shashanksola.service;

import com.shashanksola.model.RateLimitEvent;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class RateLimitTelemetryService {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong allowedRequests = new AtomicLong(0);
    private final AtomicLong blockedRequests = new AtomicLong(0);

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L); // Infinite timeout for SSE stream
        emitters.add(emitter);

        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data("SSE Stream Connected Successfully"));
        } catch (IOException e) {
            emitters.remove(emitter);
        }

        return emitter;
    }

    public void publish(RateLimitEvent event) {
        totalRequests.incrementAndGet();
        if (event.isAllowed()) {
            allowedRequests.incrementAndGet();
        } else {
            blockedRequests.incrementAndGet();
        }

        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name("rate-limit-event")
                        .data(event));
            } catch (IOException e) {
                emitters.remove(emitter);
            }
        }
    }

    public Map<String, Object> getMetricsSummary() {
        long total = totalRequests.get();
        long allowed = allowedRequests.get();
        long blocked = blockedRequests.get();
        double blockRate = total > 0 ? (blocked * 100.0 / total) : 0.0;

        return Map.of(
                "totalRequests", total,
                "allowedRequests", allowed,
                "blockedRequests", blocked,
                "blockRatePercentage", Math.round(blockRate * 100.0) / 100.0,
                "activeSubscribers", emitters.size()
        );
    }
}