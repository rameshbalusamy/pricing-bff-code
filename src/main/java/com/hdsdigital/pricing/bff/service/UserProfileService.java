package com.hdsdigital.pricing.bff.service;

import com.hdsdigital.pricing.bff.filter.GroupClaimFilter;
import com.hdsdigital.pricing.bff.model.UserProfile;
import io.micronaut.security.authentication.Authentication;
import jakarta.inject.Singleton;

import java.util.List;
import java.util.Map;

/**
 * Builds a {@link UserProfile} from an authenticated principal's attributes.
 *
 * <p>PRI-3136 — Optional claims included in the ID token:
 * {@code email}, {@code preferred_username}, {@code groups}.
 * The {@link GroupClaimFilter} ensures only PRI-related groups survive and
 * that they are also emitted as {@code roles}.
 */
@Singleton
public class UserProfileService {

    private final GroupClaimFilter groupClaimFilter;

    public UserProfileService(GroupClaimFilter groupClaimFilter) {
        this.groupClaimFilter = groupClaimFilter;
    }

    /**
     * Converts a Micronaut {@link Authentication} (backed by the validated ID token)
     * into a sanitised {@link UserProfile}.
     */
    public UserProfile fromAuthentication(Authentication auth) {
        Map<String, Object> filtered = groupClaimFilter.filter(auth.getAttributes());

        return UserProfile.builder()
                .sub(auth.getName())
                .email(stringClaim(filtered, "email"))
                .preferredUsername(stringClaim(filtered, "preferred_username"))
                .name(stringClaim(filtered, "name"))
                .groups(listClaim(filtered, "groups"))
                .roles(listClaim(filtered, "roles"))
                .build();
    }

    // ── helpers ─────────────────────────────────────────────────────────────

    private static String stringClaim(Map<String, Object> claims, String key) {
        Object value = claims.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof String s) {
            return s;
        }
        return value.toString();
    }

    @SuppressWarnings("unchecked")
    private static List<String> listClaim(Map<String, Object> claims, String key) {
        Object value = claims.get(key);
        if (value instanceof List<?>) {
            return (List<String>) value;
        }
        return List.of();
    }
}
