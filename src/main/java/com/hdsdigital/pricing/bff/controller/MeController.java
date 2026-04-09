package com.hdsdigital.pricing.bff.controller;

import com.hdsdigital.pricing.bff.model.UserProfile;
import com.hdsdigital.pricing.bff.service.UserProfileService;
import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Produces;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;

/**
 * PRI-3136 — /me endpoint.
 *
 * <p>Returns the authenticated user's profile derived from the Entra ID token.
 * Optional claims ({@code email}, {@code preferred_username}, {@code groups})
 * are configured on the {@code pricing-bff} app registration in Entra.
 *
 * <p>Group claims are filtered to PRI-related security groups before being
 * returned (see {@link com.hdsdigital.pricing.bff.filter.GroupClaimFilter}).
 * Groups are also emitted as {@code roles} per the agreed mapping.
 *
 * <p>Tokens are NEVER forwarded to the browser — this endpoint reads from
 * the server-side session only.
 */
@Controller("/me")
@Secured(SecurityRule.IS_AUTHENTICATED)
public class MeController {

    private final UserProfileService userProfileService;

    public MeController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    /**
     * GET /me — returns the current user's profile.
     *
     * @param authentication injected by Micronaut Security from the server-side session
     */
    @Get
    @Produces(MediaType.APPLICATION_JSON)
    public UserProfile me(Authentication authentication) {
        return userProfileService.fromAuthentication(authentication);
    }
}
