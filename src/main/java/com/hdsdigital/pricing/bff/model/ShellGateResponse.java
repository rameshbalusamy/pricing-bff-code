package com.hdsdigital.pricing.bff.model;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

/**
 * Response payload for the Shell gating endpoint ({@code GET /shell/gate}).
 *
 * <p>PRI-3136 — Shell gating uses the filtered group/role claim from the
 * ID token to decide whether the user has access to the Pricing shell.
 * {@code allowed} is {@code true} if the user belongs to at least one
 * PRI-related security group.
 */
@Serdeable
public record ShellGateResponse(
        boolean allowed,
        String reason,
        List<String> matchedRoles
) {}
