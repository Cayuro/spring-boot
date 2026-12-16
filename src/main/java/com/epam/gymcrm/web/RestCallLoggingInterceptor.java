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
    public static final String ERROR_MESSAGE_ATTR = "rest.errorMessage";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_ATTR, System.nanoTime());
        String target = request.getQueryString() != null
                ? request.getRequestURI() + "?" + request.getQueryString()
                : request.getRequestURI();
        LOGGER.info("REST request: {} {}", request.getMethod(), target);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        Object start = request.getAttribute(START_ATTR);
        long durationMs = start instanceof Long s ? (System.nanoTime() - s) / 1_000_000 : -1;
        String errorMessage = ex != null
                ? ex.getMessage()
                : (request.getAttribute(ERROR_MESSAGE_ATTR) instanceof String msg ? msg : null);
        if (errorMessage != null || response.getStatus() >= 400) {
            LOGGER.warn("REST response: {} {} -> {} ({} ms) message={}",
                    request.getMethod(), request.getRequestURI(), response.getStatus(), durationMs,
                    errorMessage != null ? errorMessage : "error");
        } else {
            LOGGER.info("REST response: {} {} -> {} ({} ms) message=OK",
                    request.getMethod(), request.getRequestURI(), response.getStatus(), durationMs);
        }
    }
}
