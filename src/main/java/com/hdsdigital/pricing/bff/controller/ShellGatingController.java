package com.hdsdigital.pricing.bff.controller;

import com.hdsdigital.pricing.bff.filter.GroupClaimFilter;
import com.hdsdigital.pricing.bff.model.ShellGateResponse;
import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Produces;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;

import java.util.List;

/**
 * PRI-3136 — Shell gating endpoint.
 *
 * <p>The Shell (micro-frontend host) calls {@code GET /shell/gate} to determine
 * whether the authenticated user is allowed into the Pricing application.
 *
 * <p>Access is granted if the user's filtered group list is non-empty —
 * i.e. the user belongs to at least one PRI-related security group configured
 * in {@code pricing.security.group-filter.allowed-group-ids}.
 */
@Controller("/shell")
@Secured(SecurityRule.IS_AUTHENTICATED)
public class ShellGatingController {

    private final GroupClaimFilter groupClaimFilter;

    public ShellGatingController(GroupClaimFilter groupClaimFilter) {
        this.groupClaimFilter = groupClaimFilter;
    }

    /**
     * GET /shell/gate
     *
     * <p>Returns {@code allowed: true} when the user is a member of at least
     * one PRI security group.
     */
    @Get("/gate")
    @Produces(MediaType.APPLICATION_JSON)
    public ShellGateResponse gate(Authentication authentication) {
        List<String> filteredGroups = groupClaimFilter.filteredGroups(
                authentication.getAttributes());

        boolean allowed = !filteredGroups.isEmpty();
        String reason = allowed
                ? "User is a member of a PRI security group."
                : "User has no PRI security group membership. Access denied.";

        return new ShellGateResponse(allowed, reason, filteredGroups);
    }
}
