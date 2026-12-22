
package com.sai.url_shortner_api.service;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class UrlCacheService {

    private static final String PREFIX = "url:";
    private static final String NOT_FOUND = "__NOT_FOUND__";
    private static final String SEPARATOR = "\n";

    private static final Duration URL_TTL = Duration.ofMinutes(10);
    private static final Duration NEGATIVE_TTL = Duration.ofSeconds(30);

    private final StringRedisTemplate redisTemplate;

    public record CachedUrl(Long urlId, String originalUrl) {}

    public UrlCacheService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void evict(String shortCode) {
        try {
            redisTemplate.delete(PREFIX + shortCode);
        } catch (DataAccessException ignored) {
            // Redis failure must not break the request
        }
    }

    public CachedUrl get(String shortCode) {
        try {
            String value = redisTemplate.opsForValue().get(PREFIX + shortCode);

            if (value == null || NOT_FOUND.equals(value)) {
                return null;
            }

            int separatorIndex = value.indexOf(SEPARATOR);

            if (separatorIndex == -1) {
                return null;
            }

            Long urlId = Long.parseLong(value.substring(0, separatorIndex));
            String originalUrl = value.substring(separatorIndex + 1);

            return new CachedUrl(urlId, originalUrl);

        } catch (DataAccessException | NumberFormatException ignored) {
            return null;
        }
    }

    public void cacheUrl(String shortCode, Long urlId, String originalUrl) {
        try {
            String value = urlId + SEPARATOR + originalUrl;

            redisTemplate.opsForValue().set(
                    PREFIX + shortCode,
                    value,
                    URL_TTL
            );
        } catch (DataAccessException ignored) {
            // Redis failure must not break the request
        }
    }

    public void cacheNotFound(String shortCode) {
        try {
            redisTemplate.opsForValue().set(
                    PREFIX + shortCode,
                    NOT_FOUND,
                    NEGATIVE_TTL
            );
        } catch (DataAccessException ignored) {
            // Redis failure must not break the request
        }
    }

    public boolean isNotFound(String shortCode) {
        try {
            return NOT_FOUND.equals(
                    redisTemplate.opsForValue().get(PREFIX + shortCode)
            );
        } catch (DataAccessException ignored) {
            return false;
        }
    }
}
