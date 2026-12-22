
package com.sai.url_shortner_api.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RateLimiterService {

    private static final int CAPACITY = 10;
    private static final int REFILL_RATE = 10;
    private static final int REFILL_INTERVAL_SECONDS = 60;

    private final StringRedisTemplate redisTemplate;

    private static final String LUA_SCRIPT = """
        local key = KEYS[1]
        local capacity = tonumber(ARGV[1])
        local refill_rate = tonumber(ARGV[2])
        local interval = tonumber(ARGV[3])

        local current_time = tonumber(redis.call('TIME')[1])
        local bucket = redis.call('HMGET', key, 'tokens', 'last_refill')

        local tokens = tonumber(bucket[1])
        local last_refill = tonumber(bucket[2])

        if tokens == nil then
            tokens = capacity
            last_refill = current_time
        end

        local elapsed = math.max(0, current_time - last_refill)
        local refill = math.floor(elapsed * refill_rate / interval)

        tokens = math.min(capacity, tokens + refill)

        if refill > 0 then
            last_refill = current_time
        end

        local allowed = 0

        if tokens > 0 then
            tokens = tokens - 1
            allowed = 1
        end

        redis.call('HSET', key,
            'tokens', tokens,
            'last_refill', last_refill)

        redis.call('EXPIRE', key, interval * 2)

        return {allowed, tokens}
        """;

    private final DefaultRedisScript<List> rateLimitScript;

    public RateLimiterService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;

        this.rateLimitScript = new DefaultRedisScript<>();
        this.rateLimitScript.setScriptText(LUA_SCRIPT);
        this.rateLimitScript.setResultType(List.class);
    }

    public boolean isAllowed(String clientIp) {
        List<?> result = redisTemplate.execute(
                rateLimitScript,
                List.of("rate_limit:" + clientIp),
                String.valueOf(CAPACITY),
                String.valueOf(REFILL_RATE),
                String.valueOf(REFILL_INTERVAL_SECONDS)
        );

        if (result == null || result.isEmpty()) {
            throw new IllegalStateException("Rate limiter returned an empty response");
        }

        Number allowed = (Number) result.get(0);

        return allowed.longValue() == 1L;
    }
}
