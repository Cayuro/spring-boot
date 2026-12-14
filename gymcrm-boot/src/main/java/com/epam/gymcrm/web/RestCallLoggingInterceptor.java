package com.epam.gymcrm.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Level 2 logging (REST details): logs HTTP method, URI, status, and duration without exposing credentials.
 */
public class RestCallLoggingInterceptor implements HandlerInterceptor {
    private static final Logger LOGGER = LoggerFactory.getLogger(RestCallLoggingInterceptor.class);
    private static final String START_ATTR = "rest.startTimeNanos";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_ATTR, System.nanoTime());
        LOGGER.info("REST request: {} {}", request.getMethod(), request.getRequestURI());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        Object start = request.getAttribute(START_ATTR);
        long durationMs = start instanceof Long s ? (System.nanoTime() - s) / 1_000_000 : -1;
        if (ex != null) {
            LOGGER.warn("REST response: {} {} -> {} ({} ms) error={}",
                    request.getMethod(), request.getRequestURI(), response.getStatus(), durationMs, ex.getMessage());
        } else {
            LOGGER.info("REST response: {} {} -> {} ({} ms)",
                    request.getMethod(), request.getRequestURI(), response.getStatus(), durationMs);
        }
    }
}
