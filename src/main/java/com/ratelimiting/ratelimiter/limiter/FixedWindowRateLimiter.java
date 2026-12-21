package com.ratelimiting.ratelimiter.limiter;

import com.ratelimiting.ratelimiter.model.RateLimitResult;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service("fixedWindow")
public class FixedWindowRateLimiter implements RateLimiter {
    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<List> fixedWindowScript;

    public FixedWindowRateLimiter(StringRedisTemplate redisTemplate, DefaultRedisScript<List> fixedWindowScript) {
        this.redisTemplate = redisTemplate;
        this.fixedWindowScript = fixedWindowScript;
    }

    @Override
    public RateLimitResult isAllowed(String key, int limit, int windowSeconds) {
        long nowSeconds = Instant.now().getEpochSecond();
        long currentWindow = nowSeconds / windowSeconds;
        long resetAfter = windowSeconds - (nowSeconds % windowSeconds);

        String redisKey = "rl:fw" + key + ":" +  currentWindow;

        @SuppressWarnings("unchecked")
        List<Long> result = redisTemplate.execute(
                fixedWindowScript,
                List.of(redisKey),              // KEYS[1]
                String.valueOf(limit),          // ARGV[1]
                String.valueOf(windowSeconds)   // ARGV[2]
        );


        if(result == null || result.size() < 2) {
            return new RateLimitResult(true, limit, resetAfter);
        }

        boolean allowed = result.get(0) == 1L;
        long remainingSeconds = result.get(1);
        return new RateLimitResult(allowed, remainingSeconds, resetAfter);
    }
}
