package com.hdsdigital.pricing.bff;

import io.micronaut.runtime.Micronaut;

/**
 * Entry point for pricing-bff.
 *
 * <p>Epic PRI-3132 — Entra ID identity for pricing-bff and pricing-svc-csp.
 * This BFF is a confidential Web client (server-side session, no tokens in browser).
 * It brokers OIDC login/logout, ID token claims, group filtering, and OBO calls
 * to pricing-svc-csp.
 */
public class Application {

    public static void main(String[] args) {
        Micronaut.run(Application.class, args);
    }
}
