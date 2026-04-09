package com.hdsdigital.pricing.bff.config;

import io.micronaut.context.annotation.ConfigurationProperties;
import io.micronaut.core.annotation.NonNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * Config binding for {@code pricing.svc.csp.*}.
 *
 * <p>PRI-3137 — OBO client allowlist. The {@code oboScopes} list must match
 * exactly the scopes exposed by the pricing-svc-csp app registration
 * (api://pricing-svc-csp/scope.read, api://pricing-svc-csp/scope.write).
 */
@ConfigurationProperties("pricing.svc.csp")
public class PricingSvcCspProperties {

    @NotBlank
    private String baseUrl;

    @NotEmpty
    private List<String> oboScopes;

    @NonNull
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    @NonNull
    public List<String> getOboScopes() { return oboScopes; }
    public void setOboScopes(List<String> oboScopes) { this.oboScopes = oboScopes; }
}
