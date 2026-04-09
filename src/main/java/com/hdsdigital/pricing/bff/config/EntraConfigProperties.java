package com.hdsdigital.pricing.bff.config;

import io.micronaut.context.annotation.ConfigurationProperties;
import io.micronaut.core.annotation.NonNull;
import jakarta.validation.constraints.NotBlank;

/**
 * Strongly-typed binding for {@code azure.entra.*} in application.yml.
 *
 * <p>PRI-3134 — holds the Entra app registration identity:
 * tenant-id, client-id, client-secret (dev), and authority URL.
 */
@ConfigurationProperties("azure.entra")
public class EntraConfigProperties {

    @NotBlank
    private String tenantId;

    @NotBlank
    private String clientId;

    @NotBlank
    private String clientSecret;

    @NotBlank
    private String authority;

    @NonNull
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    @NonNull
    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }

    @NonNull
    public String getClientSecret() { return clientSecret; }
    public void setClientSecret(String clientSecret) { this.clientSecret = clientSecret; }

    @NonNull
    public String getAuthority() { return authority; }
    public void setAuthority(String authority) { this.authority = authority; }
}
