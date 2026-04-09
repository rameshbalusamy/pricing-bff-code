package com.hdsdigital.pricing.bff;

import com.hdsdigital.pricing.bff.config.GroupFilterProperties;
import com.hdsdigital.pricing.bff.filter.GroupClaimFilter;
import com.hdsdigital.pricing.bff.model.UserProfile;
import com.hdsdigital.pricing.bff.service.UserProfileService;
import io.micronaut.security.authentication.Authentication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * PRI-3136 — Unit tests for {@link UserProfileService}.
 */
class UserProfileServiceTest {

    private static final String PRI_GROUP = "aaaaaaaa-0000-0000-0000-000000000001";

    private UserProfileService service;

    @BeforeEach
    void setUp() {
        GroupFilterProperties props = new GroupFilterProperties();
        props.setEnabled(true);
        props.setEmitAsRoles(true);
        props.setAllowedGroupIds(List.of(PRI_GROUP));

        service = new UserProfileService(new GroupClaimFilter(props));
    }

    @Test
    void shouldBuildProfileFromAuthentication() {
        Authentication auth = mockAuth("user-sub-123",
                "user@example.com",
                "user@example.com",
                "Test User",
                List.of(PRI_GROUP, "non-pri-group"));

        UserProfile profile = service.fromAuthentication(auth);

        assertEquals("user-sub-123", profile.sub());
        assertEquals("user@example.com", profile.email());
        assertEquals("Test User", profile.name());
        assertEquals(List.of(PRI_GROUP), profile.groups(), "Only PRI group should remain");
        assertTrue(profile.roles().contains(PRI_GROUP), "PRI group should be emitted as role");
    }

    // ── helpers ────────────────────────────────────────────────────────────

    private Authentication mockAuth(String name, String email,
                                    String preferredUsername, String displayName,
                                    List<String> groups) {
        return new Authentication() {
            @Override public String getName() { return name; }
            @Override public Collection<String> getRoles() { return List.of(); }
            @Override
            public Map<String, Object> getAttributes() {
                Map<String, Object> attrs = new HashMap<>();
                attrs.put("email", email);
                attrs.put("preferred_username", preferredUsername);
                attrs.put("name", displayName);
                attrs.put("groups", new java.util.ArrayList<>(groups));
                return attrs;
            }
        };
    }
}
