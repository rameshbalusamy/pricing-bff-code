package com.hdsdigital.pricing.bff.health;

import com.hdsdigital.pricing.bff.config.PricingSvcCspProperties;
import io.micronaut.health.HealthStatus;
import io.micronaut.management.health.indicator.HealthResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link PricingSvcCspHealthIndicator}.
 *
 * <p>Tests cover:
 * <ul>
 *   <li>Unreachable base URL → DOWN with reason.</li>
 *   <li>Base URL normalisation (trailing slash stripped).</li>
 *   <li>Correct indicator name.</li>
 *   <li>Details map contains expected keys.</li>
 * </ul>
 */
class PricingSvcCspHealthIndicatorTest {

    private PricingSvcCspProperties cspProps;

    @BeforeEach
    void setUp() {
        cspProps = mock(PricingSvcCspProperties.class);
        when(cspProps.getOboScopes())
                .thenReturn(List.of(
                        "api://pricing-svc-csp/scope.read",
                        "api://pricing-svc-csp/scope.write"));
    }

    @Test
    void shouldReturnDownWhenServiceUnreachable() {
        when(cspProps.getBaseUrl()).thenReturn("http://127.0.0.1:19998");

        PricingSvcCspHealthIndicator indicator = new PricingSvcCspHealthIndicator(cspProps);
        HealthResult result = Mono.from(indicator.getResult()).block();

        assertNotNull(result);
        assertEquals(HealthStatus.DOWN, result.getStatus(),
                "Should be DOWN when pricing-svc-csp is unreachable");
    }

    @Test
    void shouldReturnIndicatorNamePricingSvcCsp() {
        when(cspProps.getBaseUrl()).thenReturn("http://127.0.0.1:19998");

        PricingSvcCspHealthIndicator indicator = new PricingSvcCspHealthIndicator(cspProps);
        HealthResult result = Mono.from(indicator.getResult()).block();

        assertNotNull(result);
        assertEquals("pricing-svc-csp", result.getName(),
                "Indicator name must be 'pricing-svc-csp'");
    }

    @Test
    void shouldStripTrailingSlashFromBaseUrl() {
        // Trailing slash in base-url must not produce double-slash in probe URL
        when(cspProps.getBaseUrl()).thenReturn("http://127.0.0.1:19998/");

        PricingSvcCspHealthIndicator indicator = new PricingSvcCspHealthIndicator(cspProps);
        HealthResult result = Mono.from(indicator.getResult()).block();

        assertNotNull(result);
        @SuppressWarnings("unchecked")
        Map<String, Object> details = (Map<String, Object>) result.getDetails();
        String baseUrl = (String) details.get("baseUrl");
        assertFalse(baseUrl.endsWith("/"),
                "baseUrl in details should not have trailing slash");
    }

    @Test
    void shouldIncludeBaseUrlAndReasonInDetails() {
        when(cspProps.getBaseUrl()).thenReturn("http://127.0.0.1:19998");

        PricingSvcCspHealthIndicator indicator = new PricingSvcCspHealthIndicator(cspProps);
        HealthResult result = Mono.from(indicator.getResult()).block();

        assertNotNull(result);
        @SuppressWarnings("unchecked")
        Map<String, Object> details = (Map<String, Object>) result.getDetails();

        assertTrue(details.containsKey("baseUrl"),  "details must contain 'baseUrl'");
        assertTrue(details.containsKey("probeUrl"), "details must contain 'probeUrl'");
        assertTrue(details.containsKey("reason"),   "details must contain 'reason' on DOWN");
    }
}
