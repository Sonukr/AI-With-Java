package com.dec.ai.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Pattern SECRETS = Pattern.compile(
            "(\"(?:password|token)\"\\s*:\\s*\")(?:\\\\.|[^\"\\\\])*\"?",
            Pattern.CASE_INSENSITIVE);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        return req.getRequestURI().startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        var request = new ContentCachingRequestWrapper(req, 10_000);
        var response = new ContentCachingResponseWrapper(res);
        String requestId = UUID.randomUUID().toString().substring(0, 8);
        MDC.put("requestId", requestId);
        response.setHeader("X-Request-Id", requestId);
        long start = System.currentTimeMillis();
        try {
            chain.doFilter(request, response);
        } finally {
            log.info("{} {} -> {} ({} ms) request={} response={}",
                    req.getMethod(), req.getRequestURI(), response.getStatus(),
                    System.currentTimeMillis() - start,
                    clean(request.getContentAsByteArray()),
                    clean(response.getContentAsByteArray()));
            response.copyBodyToResponse();
            MDC.remove("requestId");
        }
    }

    private String clean(byte[] body) {
        String text = new String(body, StandardCharsets.UTF_8);
        text = SECRETS.matcher(text).replaceAll("$1***\"").replaceAll("[\\r\\n]+", " ");
        return text.length() > 1000 ? text.substring(0, 1000) + "..." : text;
    }
}