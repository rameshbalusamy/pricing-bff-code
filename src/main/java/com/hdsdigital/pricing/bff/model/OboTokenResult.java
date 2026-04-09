package com.hdsdigital.pricing.bff.model;

import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;
import java.util.Set;

/**
 * Internal model holding the result of an OBO token exchange.
 *
 * <p>PRI-3137 — After the BFF receives the user's access token (or uses the
 * ID token assertion), it exchanges it for a scoped token targeting
 * {@code pricing-svc-csp}. This model is stored server-side (never sent
 * to the browser).
 */
@Serdeable
public record OboTokenResult(
        String accessToken,
        Set<String> scopes,
        Instant expiresOn
) {}
