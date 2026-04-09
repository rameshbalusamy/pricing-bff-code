package com.hdsdigital.pricing.bff.health;

import com.hdsdigital.pricing.bff.config.EntraConfigProperties;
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
 * Health indicator for Microsoft Entra ID (Azure AD) JWKS endpoint.
 *
 * <p>PRI-3136 — The BFF validates every ID token against Entra's public JWKS.
 * If the JWKS endpoint is unreachable, token validation will fail for all users.
 * This indicator surfaces that dependency as part of {@code GET /health}.
 *
 * <p>Checks: {@code GET https://login.microsoftonline.com/{tenant}/discovery/v2.0/keys}
 * and expects HTTP 200. Reports {@link HealthStatus#DOWN} on any non-200 or
 * network failure, with the HTTP status code or exception message as detail.
 *
 * <p>Runs on a dedicated thread (not the Netty event loop) via {@link Mono#fromCallable}.
 */
@Singleton
public class EntraJwksHealthIndicator implements HealthIndicator {

    private static final Logger LOG = LoggerFactory.getLogger(EntraJwksHealthIndicator.class);
    private static final String INDICATOR_NAME = "entra-jwks";
    private static final int    CONNECT_TIMEOUT_MS = 4_000;
    private static final int    READ_TIMEOUT_MS    = 4_000;

    private final String jwksUrl;

    public EntraJwksHealthIndicator(EntraConfigProperties entraConfig) {
        // Construct the JWKS URL from the authority property.
        // authority = https://login.microsoftonline.com/{tenant}/
        // JWKS      = https://login.microsoftonline.com/{tenant}/discovery/v2.0/keys
        String authority = entraConfig.getAuthority();
        this.jwksUrl = authority.endsWith("/")
                ? authority + "discovery/v2.0/keys"
                : authority + "/discovery/v2.0/keys";
    }

    @Override
    public Publisher<HealthResult> getResult() {
        return Mono.fromCallable(this::probe)
                   .onErrorResume(ex -> Mono.just(buildDown(ex.getMessage())));
    }

    // ── probe ────────────────────────────────────────────────────────────────

    private HealthResult probe() {
        LOG.debug("Probing Entra JWKS endpoint: {}", jwksUrl);
        HttpURLConnection conn = null;
        try {
            URL url = URI.create(jwksUrl).toURL();
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setInstanceFollowRedirects(true);

            int httpStatus = conn.getResponseCode();
            if (httpStatus == HttpURLConnection.HTTP_OK) {
                LOG.debug("Entra JWKS probe OK (HTTP {})", httpStatus);
                return buildUp(httpStatus);
            } else {
                LOG.warn("Entra JWKS probe returned HTTP {}", httpStatus);
                return buildDown("HTTP " + httpStatus + " from " + jwksUrl);
            }
        } catch (Exception e) {
            LOG.warn("Entra JWKS probe failed: {}", e.getMessage());
            return buildDown(e.getMessage());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    // ── builders ─────────────────────────────────────────────────────────────

    private HealthResult buildUp(int httpStatus) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("url",        jwksUrl);
        details.put("httpStatus", httpStatus);
        return HealthResult.builder(INDICATOR_NAME, HealthStatus.UP)
                           .details(details)
                           .build();
    }

    private HealthResult buildDown(String reason) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("url",    jwksUrl);
        details.put("reason", reason);
        return HealthResult.builder(INDICATOR_NAME, HealthStatus.DOWN)
                           .details(details)
                           .build();
    }
}
