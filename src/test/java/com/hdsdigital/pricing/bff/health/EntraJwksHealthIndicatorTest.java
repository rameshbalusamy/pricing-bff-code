package com.hdsdigital.pricing.bff.health;

import com.hdsdigital.pricing.bff.config.EntraConfigProperties;
import io.micronaut.health.HealthStatus;
import io.micronaut.management.health.indicator.HealthResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link EntraJwksHealthIndicator}.
 *
 * <p>Because the indicator makes a real HTTP call, we test the two scenarios
 * we can control without a live network:
 * <ul>
 *   <li>Valid authority URL that constructs the JWKS URL correctly.</li>
 *   <li>Completely invalid URL (non-routable) → DOWN with a reason.</li>
 * </ul>
 *
 * Integration tests (real Entra endpoint) should run in CI only.
 */
class EntraJwksHealthIndicatorTest {

    private EntraConfigProperties entraConfig;

    @BeforeEach
    void setUp() {
        entraConfig = mock(EntraConfigProperties.class);
    }

    @Test
    void shouldBuildJwksUrlWithTrailingSlashOnAuthority() {
        when(entraConfig.getAuthority())
                .thenReturn("https://login.microsoftonline.com/test-tenant/");

        EntraJwksHealthIndicator indicator = new EntraJwksHealthIndicator(entraConfig);

        // Probe will fail in unit test (no real network) — we verify it returns DOWN
        // with the correctly constructed URL in the details, not an NPE or crash.
        HealthResult result = Mono.from(indicator.getResult()).block();

        assert result != null;
        // Status is DOWN (no real Entra in unit test) — that is expected here
        // The important thing: indicator did not throw and returned a structured result.
        Object url = ((java.util.Map<?, ?>) result.getDetails()).get("url");
        assertEquals(
                "https://login.microsoftonline.com/test-tenant/discovery/v2.0/keys",
                url,
                "JWKS URL should append discovery/v2.0/keys to authority");
    }

    @Test
    void shouldBuildJwksUrlWithoutTrailingSlashOnAuthority() {
        when(entraConfig.getAuthority())
                .thenReturn("https://login.microsoftonline.com/test-tenant");

        EntraJwksHealthIndicator indicator = new EntraJwksHealthIndicator(entraConfig);
        HealthResult result = Mono.from(indicator.getResult()).block();

        assert result != null;
        Object url = ((java.util.Map<?, ?>) result.getDetails()).get("url");
        assertEquals(
                "https://login.microsoftonline.com/test-tenant/discovery/v2.0/keys",
                url,
                "JWKS URL should handle missing trailing slash on authority");
    }

    @Test
    void shouldReturnDownWhenEndpointUnreachable() {
        // Use a non-routable address so the probe always fails quickly
        when(entraConfig.getAuthority()).thenReturn("http://127.0.0.1:19999/");

        EntraJwksHealthIndicator indicator = new EntraJwksHealthIndicator(entraConfig);
        HealthResult result = Mono.from(indicator.getResult()).block();

        assert result != null;
        assertEquals(HealthStatus.DOWN, result.getStatus(),
                "Should report DOWN when JWKS endpoint is unreachable");

        Object reason = ((java.util.Map<?, ?>) result.getDetails()).get("reason");
        assert reason != null : "reason detail should be present on DOWN status";
    }

    @Test
    void shouldReturnIndicatorNameEntraJwks() {
        when(entraConfig.getAuthority()).thenReturn("http://127.0.0.1:19999/");

        EntraJwksHealthIndicator indicator = new EntraJwksHealthIndicator(entraConfig);
        HealthResult result = Mono.from(indicator.getResult()).block();

        assert result != null;
        assertEquals("entra-jwks", result.getName(),
                "Indicator name must be 'entra-jwks'");
    }
}
