package com.example.fraud.config;

import com.example.fraud.service.LatencyMetricsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class LatencyMetricsFilter extends OncePerRequestFilter {

    private final LatencyMetricsService latencyMetricsService;

    public LatencyMetricsFilter(LatencyMetricsService latencyMetricsService) {
        this.latencyMetricsService = latencyMetricsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String uri = request.getRequestURI();
        if (uri != null && uri.startsWith("/api/") && !uri.equals("/api/dashboard/metrics")) {
            long start = System.nanoTime();
            try {
                filterChain.doFilter(request, response);
            } finally {
                latencyMetricsService.recordLatencyNanos(System.nanoTime() - start);
            }
        } else {
            filterChain.doFilter(request, response);
        }
    }
}
