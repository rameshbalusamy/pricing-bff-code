package com.hdsdigital.pricing.bff.config;

import com.microsoft.aad.msal4j.ClientSecret;
import com.microsoft.aad.msal4j.ConfidentialClientApplication;
import io.micronaut.context.annotation.Factory;
import jakarta.inject.Singleton;

import java.net.MalformedURLException;

/**
 * Produces a singleton {@link ConfidentialClientApplication} for MSAL4J.
 *
 * <p>PRI-3137 — The {@code pricing-bff} client is pre-authorized on
 * {@code pricing-svc-csp} (OBO allowlist). This bean performs the
 * On-Behalf-Of token exchange so the BFF can call pricing-svc-csp
 * with a scoped access token without re-prompting the user.
 *
 * <p>Dev config uses client secret (PRI-3134). For production, swap
 * {@link ClientSecret} for an {@code IClientCertificate} per the Jira spec.
 */
@Factory
public class MsalClientConfig {

    /**
     * Builds the MSAL4J {@link ConfidentialClientApplication} singleton.
     *
     * <p>{@link ConfidentialClientApplication#builder} declares
     * {@link MalformedURLException} on {@code .authority()} — wrapped here
     * into an unchecked {@link IllegalStateException} so Micronaut's
     * {@code @Factory} lifecycle handles it cleanly at startup.
     */
    @Singleton
    public ConfidentialClientApplication confidentialClientApplication(
            EntraConfigProperties entra) {
        try {
            return ConfidentialClientApplication
                    .builder(
                            entra.getClientId(),
                            ClientSecret.create(entra.getClientSecret()))
                    .authority(entra.getAuthority())
                    .build();
        } catch (MalformedURLException e) {
            throw new IllegalStateException(
                    "Invalid Entra authority URL: " + entra.getAuthority() +
                    " — check azure.entra.authority in application.properties", e);
        }
    }
}
