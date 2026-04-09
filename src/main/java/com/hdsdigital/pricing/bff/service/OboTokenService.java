package com.hdsdigital.pricing.bff.service;

import com.hdsdigital.pricing.bff.config.PricingSvcCspProperties;
import com.hdsdigital.pricing.bff.model.OboTokenResult;
import com.microsoft.aad.msal4j.ConfidentialClientApplication;
import com.microsoft.aad.msal4j.IAuthenticationResult;
import com.microsoft.aad.msal4j.OnBehalfOfParameters;
import com.microsoft.aad.msal4j.UserAssertion;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashSet;
import java.util.concurrent.ExecutionException;

/**
 * PRI-3137 — Pre-authorize pricing-bff on pricing-svc-csp (OBO client allowlist).
 *
 * <p>This service performs the OAuth2 On-Behalf-Of (OBO) flow:
 * <ol>
 *   <li>BFF receives the user's ID/access token from the session.</li>
 *   <li>BFF exchanges it for a scoped access token targeting
 *       {@code pricing-svc-csp} using MSAL4J.</li>
 *   <li>The resulting token is forwarded as {@code Authorization: Bearer …}
 *       on downstream calls to {@code pricing-svc-csp}.</li>
 * </ol>
 *
 * <p>Pre-requisite (PRI-3137): Under "Expose an API" on the
 * {@code pricing-svc-csp} app registration, {@code pricing-bff}'s client ID
 * must be listed as an authorized client application for the scopes
 * {@code api://pricing-svc-csp/scope.read} and
 * {@code api://pricing-svc-csp/scope.write}.
 * Without this, the OBO exchange fails with AADSTS65001.
 */
@Singleton
public class OboTokenService {

    private static final Logger LOG = LoggerFactory.getLogger(OboTokenService.class);

    private final ConfidentialClientApplication msalClient;
    private final PricingSvcCspProperties cspProps;

    public OboTokenService(ConfidentialClientApplication msalClient,
                           PricingSvcCspProperties cspProps) {
        this.msalClient = msalClient;
        this.cspProps   = cspProps;
    }

    /**
     * Exchange {@code userAccessToken} (the BFF's inbound token) for a
     * {@code pricing-svc-csp}-scoped token via OBO.
     *
     * @param userAccessToken the raw access token received from Entra for the BFF
     * @return {@link OboTokenResult} containing the downstream access token
     * @throws OboExchangeException if MSAL4J fails or AADSTS65001 is returned
     */
    public OboTokenResult exchangeForCspToken(String userAccessToken) {
        var scopes = new LinkedHashSet<>(cspProps.getOboScopes());
        LOG.debug("OBO exchange requested for scopes: {}", scopes);

        OnBehalfOfParameters params = OnBehalfOfParameters.builder(
                scopes,
                new UserAssertion(userAccessToken))
                .build();

        try {
            IAuthenticationResult result = msalClient
                    .acquireToken(params)
                    .get();

            LOG.debug("OBO exchange succeeded; token expires: {}", result.expiresOnDate());

            return new OboTokenResult(
                    result.accessToken(),
                    scopes,
                    result.expiresOnDate().toInstant());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OboExchangeException("OBO exchange interrupted", e);
        } catch (ExecutionException e) {
            throw new OboExchangeException(
                    "OBO exchange failed — ensure pricing-bff is pre-authorized on " +
                    "pricing-svc-csp (PRI-3137). Cause: " + e.getCause().getMessage(), e);
        }
    }

    // ── Typed exception ────────────────────────────────────────────────────

    public static final class OboExchangeException extends RuntimeException {
        public OboExchangeException(String msg, Throwable cause) { super(msg, cause); }
    }
}
