package com.ratelimiting.ratelimiter.filter;

import com.ratelimiting.ratelimiter.limiter.RateLimiter;
import com.ratelimiting.ratelimiter.model.RateLimitResult;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiter rateLimiter;

    public RateLimitFilter(@Qualifier("slidingWindow") RateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String clientKey = request.getRemoteAddr();

        RateLimitResult result = rateLimiter.isAllowed(clientKey, 5, 60);

        response.setHeader("X-RateLimit-Limit", "5");
        response.setHeader("X-RateLimit-Remaining", String.valueOf(result.remaining()));

        if (!result.allowed()) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(result.resetAfterSeconds()));
            response.setContentType("application/json");
            response.getWriter().write("{\"error\": \"Too Many Requests\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

}

