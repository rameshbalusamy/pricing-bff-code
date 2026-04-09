package com.hdsdigital.pricing.bff.controller;

import com.hdsdigital.pricing.bff.model.OboTokenResult;
import com.hdsdigital.pricing.bff.service.OboTokenService;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Produces;
import io.micronaut.http.client.HttpClient;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;
import jakarta.inject.Named;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * PRI-3137 — OBO proxy to pricing-svc-csp.
 *
 * <p>Any authenticated GET to {@code /api/{+path}} is forwarded to
 * {@code pricing-svc-csp} with an OBO-exchanged Bearer token.
 *
 * <p>The {@link HttpClient} is injected via the {@code "cspClient"} named
 * qualifier — declared in {@link com.hdsdigital.pricing.bff.config.HttpClientFactory}
 * so that the {@code pricing.svc.csp.base-url} property resolves correctly
 * at startup rather than at injection time.
 *
 * <h3>OBO flow</h3>
 * <ol>
 *   <li>User authenticates via Entra OIDC — Micronaut Security stores the
 *       access token in the server-side session.</li>
 *   <li>BFF extracts the raw token from {@link Authentication} attributes.</li>
 *   <li>{@link OboTokenService} exchanges it for a pricing-svc-csp-scoped token.</li>
 *   <li>BFF forwards the request with the new Bearer token.</li>
 * </ol>
 *
 * <p><strong>Pre-requisite (PRI-3137):</strong> pricing-bff's client ID must be
 * listed as an authorized application on pricing-svc-csp's "Expose an API →
 * Authorized client applications" in Entra, with scopes scope.read and scope.write.
 * Without this the OBO exchange fails with AADSTS65001.
 */
@Controller("/api")
@Secured(SecurityRule.IS_AUTHENTICATED)
public class OboProxyController {

    private static final Logger LOG = LoggerFactory.getLogger(OboProxyController.class);

    private final OboTokenService oboTokenService;
    private final HttpClient cspHttpClient;

    public OboProxyController(OboTokenService oboTokenService,
                               @Named("cspClient") HttpClient cspHttpClient) {
        this.oboTokenService = oboTokenService;
        this.cspHttpClient   = cspHttpClient;
    }

    /**
     * Proxy GET /api/{+path} → pricing-svc-csp with an OBO bearer token.
     *
     * @param path           downstream path (e.g. "prices/list")
     * @param authentication current principal — provides the inbound access token
     */
    @Get("/{+path}")
    @Produces(MediaType.APPLICATION_JSON)
    public HttpResponse<String> proxyGet(@PathVariable String path,
                                         Authentication authentication) {

        String inboundToken = extractAccessToken(authentication);
        LOG.debug("OBO proxy GET /{} for user={}", path, authentication.getName());

        OboTokenResult obo = oboTokenService.exchangeForCspToken(inboundToken);

        HttpRequest<?> downstream = HttpRequest
                .GET("/" + path)
                .bearerAuth(obo.accessToken())
                .accept(MediaType.APPLICATION_JSON_TYPE);

        return cspHttpClient.toBlocking().exchange(downstream, String.class);
    }

    // ── helpers ─────────────────────────────────────────────────────────────

    /**
     * Extracts the raw OAuth2 access token from the authenticated principal.
     *
     * <p>Micronaut Security OAuth2 stores the access token under the key
     * {@code "access_token"} in the session attributes. Falls back to
     * {@code "id_token"} for flows that only issue an ID token.
     */
    private static String extractAccessToken(Authentication auth) {
        Object raw = auth.getAttributes().get("access_token");
        if (raw instanceof String token) {
            return token;
        }
        raw = auth.getAttributes().get("id_token");
        if (raw instanceof String token) {
            return token;
        }
        throw new IllegalStateException(
                "No access_token or id_token found in session. " +
                "Ensure micronaut.security.oauth2 is configured correctly (PRI-3134).");
    }
}
