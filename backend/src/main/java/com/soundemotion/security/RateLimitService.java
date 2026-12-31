package com.soundemotion.security;

import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class RateLimitService {

    private final ConcurrentHashMap<String, Counter> counters = new ConcurrentHashMap<>();

    public RateCheck check(String key, int limit, long windowSeconds) {
        if (limit <= 0) {
            return new RateCheck(true, 0);
        }
        long now = System.currentTimeMillis();
        long windowMs = windowSeconds * 1000L;
        long[] retryAfter = {0L};

        Counter result = counters.compute(key, (k, existing) -> {
            if (existing == null || now - existing.startedAtMs >= windowMs) {
                return new Counter(now, 1);
            }
            if (existing.count < limit) {
                return new Counter(existing.startedAtMs, existing.count + 1);
            }
            retryAfter[0] = Math.max(1L, (windowMs - (now - existing.startedAtMs) + 999L) / 1000L);
            return existing;
        });

        if (counters.size() > 5000) {
            counters.entrySet().removeIf(entry -> now - entry.getValue().startedAtMs >= windowMs * 2);
        }
        return new RateCheck(retryAfter[0] == 0L, retryAfter[0]);
    }

    public record RateCheck(boolean allowed, long retryAfterSeconds) {
    }

    private record Counter(long startedAtMs, int count) {
    }
}
