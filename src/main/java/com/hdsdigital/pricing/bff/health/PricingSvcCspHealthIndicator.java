package com.hdsdigital.pricing.bff.health;

import com.hdsdigital.pricing.bff.config.PricingSvcCspProperties;
import io.micronaut.health.HealthStatus;
import io.micronaut.management.health.indicator.HealthIndicator;
import io.micronaut.management.health.indicator.HealthResult;
import jakarta.inject.Singleton;
import org.reactivestreams.Publisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Health indicator for the {@code pricing-svc-csp} downstream API.
 *
 * <p>PRI-3137 — The BFF proxies all {@code /api/**} requests to pricing-svc-csp
 * via OBO token exchange. If pricing-svc-csp is unreachable, all proxied calls
 * fail. This indicator probes the downstream service's own {@code /health} or
 * root endpoint and surfaces the result under {@code GET /health}.
 *
 * <h3>Probe strategy</h3>
 * <ul>
 *   <li>Attempts {@code GET {baseUrl}/health} first (standard convention).</li>
 *   <li>Falls back to {@code GET {baseUrl}/} if the service does not expose
 *       a {@code /health} endpoint (accepts 200–499 as "reachable").</li>
 *   <li>HTTP 5xx or network failure → {@link HealthStatus#DOWN}.</li>
 *   <li>HTTP 401/403 is treated as {@link HealthStatus#UP} — the service is
 *       running, the BFF's probe just isn't authenticated (expected).</li>
 * </ul>
 *
 * <p>Runs on a dedicated thread (not the Netty event loop) via
 * {@link Mono#fromCallable}.
 */
@Singleton
public class PricingSvcCspHealthIndicator implements HealthIndicator {

    private static final Logger LOG = LoggerFactory.getLogger(PricingSvcCspHealthIndicator.class);
    private static final String INDICATOR_NAME     = "pricing-svc-csp";
    private static final int    CONNECT_TIMEOUT_MS = 4_000;
    private static final int    READ_TIMEOUT_MS    = 4_000;

    private final String baseUrl;

    public PricingSvcCspHealthIndicator(PricingSvcCspProperties cspProps) {
        String url = cspProps.getBaseUrl();
        this.baseUrl = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    @Override
    public Publisher<HealthResult> getResult() {
        return Mono.fromCallable(this::probe)
                   .onErrorResume(ex -> Mono.just(buildDown(baseUrl + "/health", ex.getMessage())));
    }

    // ── probe ────────────────────────────────────────────────────────────────

    private HealthResult probe() {
        // Try /health first, then fall back to root
        String probeUrl = baseUrl + "/health";
        int httpStatus = httpGet(probeUrl);

        // If /health is 404 (service doesn't expose it), fall back to root
        if (httpStatus == HttpURLConnection.HTTP_NOT_FOUND) {
            probeUrl = baseUrl + "/";
            httpStatus = httpGet(probeUrl);
        }

        return evaluate(probeUrl, httpStatus);
    }

    private int httpGet(String urlStr) {
        HttpURLConnection conn = null;
        try {
            URL url = URI.create(urlStr).toURL();
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setInstanceFollowRedirects(true);
            return conn.getResponseCode();
        } catch (Exception e) {
            LOG.warn("pricing-svc-csp probe to {} failed: {}", urlStr, e.getMessage());
            return -1;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private HealthResult evaluate(String probeUrl, int httpStatus) {
        if (httpStatus == -1) {
            return buildDown(probeUrl, "Connection refused or timed out");
        }

        // 401/403 means the service is up but our probe isn't authenticated — treat as UP
        // 5xx means service error — treat as DOWN
        boolean isUp = httpStatus < 500;

        if (isUp) {
            LOG.debug("pricing-svc-csp probe OK (HTTP {})", httpStatus);
            return buildUp(probeUrl, httpStatus);
        } else {
            LOG.warn("pricing-svc-csp probe returned HTTP {}", httpStatus);
            return buildDown(probeUrl, "HTTP " + httpStatus + " from " + probeUrl);
        }
    }

    // ── builders ─────────────────────────────────────────────────────────────

    private HealthResult buildUp(String probeUrl, int httpStatus) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("baseUrl",    baseUrl);
        details.put("probeUrl",   probeUrl);
        details.put("httpStatus", httpStatus);
        details.put("oboScopes",  "api://pricing-svc-csp/scope.read, api://pricing-svc-csp/scope.write");
        return HealthResult.builder(INDICATOR_NAME, HealthStatus.UP)
                           .details(details)
                           .build();
    }

    private HealthResult buildDown(String probeUrl, String reason) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("baseUrl",  baseUrl);
        details.put("probeUrl", probeUrl);
        details.put("reason",   reason);
        return HealthResult.builder(INDICATOR_NAME, HealthStatus.DOWN)
                           .details(details)
                           .build();
    }
}
