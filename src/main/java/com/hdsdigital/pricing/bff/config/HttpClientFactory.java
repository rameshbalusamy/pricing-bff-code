package com.hdsdigital.pricing.bff.config;

import io.micronaut.context.annotation.Factory;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.HttpClientConfiguration;
import io.micronaut.http.client.DefaultHttpClientConfiguration;
import jakarta.inject.Named;
import jakarta.inject.Singleton;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Produces the named {@link HttpClient} beans used by proxy controllers.
 *
 * <p>Using a {@code @Factory} + {@code @Named} qualifier is the correct
 * Micronaut pattern when the base URL is read from configuration at startup
 * (rather than hardcoded in a {@code @Client} annotation). This avoids the
 * limitation where {@code @Client("${property}")} cannot be used on constructor
 * parameters without a pre-declared bean.
 *
 * <p>PRI-3137 — the {@code cspClient} bean targets {@code pricing-svc-csp}.
 */
@Factory
public class HttpClientFactory {

    private final PricingSvcCspProperties cspProps;

    public HttpClientFactory(PricingSvcCspProperties cspProps) {
        this.cspProps = cspProps;
    }

    /**
     * HTTP client pre-configured with the pricing-svc-csp base URL.
     * Injected into {@link com.hdsdigital.pricing.bff.controller.OboProxyController}
     * via {@code @Named("cspClient")}.
     */
    @Singleton
    @Named("cspClient")
    public HttpClient cspHttpClient() {
        try {
            HttpClientConfiguration config = new DefaultHttpClientConfiguration();
            return HttpClient.create(new URI(cspProps.getBaseUrl()).toURL(), config);
        } catch (URISyntaxException | java.net.MalformedURLException e) {
            throw new IllegalStateException(
                    "Invalid pricing-svc-csp base URL: " + cspProps.getBaseUrl() +
                    " — check pricing.svc.csp.base-url in application.properties", e);
        }
    }
}
