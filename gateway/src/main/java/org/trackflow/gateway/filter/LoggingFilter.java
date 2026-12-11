package org.trackflow.gateway.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@Slf4j
public class LoggingFilter extends OncePerRequestFilter {

    public static final String CORRELATION_HEADER = "X-Correlation-ID";
    public static final String MDC_KEY = "correlationId";

    private static final Pattern VALID_ID =
            Pattern.compile("^[A-Za-z0-9_-]{1,64}$");

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String correlationId = resolveCorrelationId(request);
        long startTime = System.currentTimeMillis();

        MDC.put(MDC_KEY, correlationId);
        response.setHeader(CORRELATION_HEADER, correlationId);

        String method = request.getMethod();
        String uri = request.getRequestURI();

        try {
            log.info("========== INCOMING REQUEST ==========");
            log.info("Correlation ID : {}", correlationId);
            log.info("Method         : {}", method);
            log.info("URI            : {}", uri);
            log.info("Remote Address : {}", request.getRemoteAddr());
            log.info("Content Type   : {}", request.getContentType());
            log.info("Authorization  : {}",
                    request.getHeader("Authorization") != null
                            ? "Bearer token present"
                            : "No token provided");

            log.debug("Request Headers:");
            Collections.list(request.getHeaderNames())
                    .forEach(header -> {
                        // Ne jamais afficher les tokens ou les données sensibles
                        if (!header.equalsIgnoreCase("Authorization")
                                && !header.equalsIgnoreCase("Cookie")) {
                            log.debug("{}: {}", header, request.getHeader(header));
                        }
                    });

            log.info("Passing request to filter chain...");

            filterChain.doFilter(
                    new CorrelationRequest(request, correlationId),
                    response
            );

            log.info("Filter chain completed successfully.");

        } catch (IOException | ServletException ex) {
            log.error("Request processing exception!");
            log.error("Exception Type    : {}", ex.getClass().getName());
            log.error("Exception Message : {}", ex.getMessage(), ex);
            throw ex;

        } catch (RuntimeException ex) {
            log.error("Unexpected runtime exception!");
            log.error("Exception Type    : {}", ex.getClass().getName());
            log.error("Exception Message : {}", ex.getMessage(), ex);
            throw ex;

        } finally {
            long duration = System.currentTimeMillis() - startTime;

            log.info("========== OUTGOING RESPONSE ==========");
            log.info("Correlation ID : {}", correlationId);
            log.info("Method         : {}", method);
            log.info("URI            : {}", uri);
            log.info("HTTP Status    : {}", response.getStatus());
            log.info("Duration       : {} ms", duration);
            log.info("=======================================");

            MDC.remove(MDC_KEY);
        }
    }

    private String resolveCorrelationId(HttpServletRequest request) {
        String incoming = request.getHeader(CORRELATION_HEADER);

        return (incoming != null && VALID_ID.matcher(incoming).matches())
                ? incoming
                : UUID.randomUUID().toString();
    }

    private static class CorrelationRequest extends HttpServletRequestWrapper {

        private final String correlationId;

        CorrelationRequest(
                HttpServletRequest request,
                String correlationId
        ) {
            super(request);
            this.correlationId = correlationId;
        }

        @Override
        public String getHeader(String name) {
            return CORRELATION_HEADER.equalsIgnoreCase(name)
                    ? correlationId
                    : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            return CORRELATION_HEADER.equalsIgnoreCase(name)
                    ? Collections.enumeration(List.of(correlationId))
                    : super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Set<String> names =
                    new LinkedHashSet<>(Collections.list(super.getHeaderNames()));

            names.add(CORRELATION_HEADER);
            return Collections.enumeration(names);
        }
    }
}