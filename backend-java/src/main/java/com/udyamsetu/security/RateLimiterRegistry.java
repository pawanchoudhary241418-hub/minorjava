package com.udyamsetu.security;

import com.udyamsetu.config.UdyamProperties;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class RateLimiterRegistry {

    private final UdyamProperties properties;
    private final Map<String, SlidingWindowRateLimiter> limiters = new ConcurrentHashMap<>();

    public RateLimiterRegistry(UdyamProperties properties) {
        this.properties = properties;
    }

    public SlidingWindowRateLimiter authLoginLimiter() {
        return limiters.computeIfAbsent(
                "login:" + properties.getAuthLoginRequestsPerMinute(),
                k -> new SlidingWindowRateLimiter(properties.getAuthLoginRequestsPerMinute())
        );
    }

    public SlidingWindowRateLimiter assistantLimiter() {
        return limiters.computeIfAbsent(
                "assistant:" + properties.getAssistantRequestsPerMinute(),
                k -> new SlidingWindowRateLimiter(properties.getAssistantRequestsPerMinute())
        );
    }

    public SlidingWindowRateLimiter productionEndpointLimiter(String path, int rpm) {
        return limiters.computeIfAbsent("prod:" + path + ":" + rpm, k -> new SlidingWindowRateLimiter(rpm));
    }

    public void resetAll() {
        limiters.values().forEach(SlidingWindowRateLimiter::reset);
    }
}
