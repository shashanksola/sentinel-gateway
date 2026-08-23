package com.shashanksola.model;

import java.util.UUID;

public class RateLimitEvent {
    private final String id;
    private final long timestamp;
    private final String clientKey;
    private final String algorithm;
    private final boolean allowed;
    private final long remainingTokens;
    private final long capacity;
    private final long retryAfterSeconds;
    private final Long resetTimestamp;
    private final String endpoint;

    public RateLimitEvent(String clientKey, String algorithm, boolean allowed, long remainingTokens, long capacity, long retryAfterSeconds, Long resetTimestamp, String endpoint) {
        this.id = UUID.randomUUID().toString();
        this.timestamp = System.currentTimeMillis();
        this.clientKey = clientKey;
        this.algorithm = algorithm;
        this.allowed = allowed;
        this.remainingTokens = remainingTokens;
        this.capacity = capacity;
        this.retryAfterSeconds = retryAfterSeconds;
        this.resetTimestamp = resetTimestamp;
        this.endpoint = endpoint;
    }

    public String getId() { return id; }
    public long getTimestamp() { return timestamp; }
    public String getClientKey() { return clientKey; }
    public String getAlgorithm() { return algorithm; }
    public boolean isAllowed() { return allowed; }
    public long getRemainingTokens() { return remainingTokens; }
    public long getCapacity() { return capacity; }
    public long getRetryAfterSeconds() { return retryAfterSeconds; }
    public Long getResetTimestamp() { return resetTimestamp; }
    public String getEndpoint() { return endpoint; }
}