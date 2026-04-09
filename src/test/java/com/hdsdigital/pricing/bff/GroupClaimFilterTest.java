package com.hdsdigital.pricing.bff;

import com.hdsdigital.pricing.bff.config.GroupFilterProperties;
import com.hdsdigital.pricing.bff.filter.GroupClaimFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * PRI-3136 — Unit tests for {@link GroupClaimFilter}.
 *
 * Verifies that:
 * - Non-PRI groups are stripped from the groups claim.
 * - Filtered groups are emitted as roles when emitAsRoles=true.
 * - Empty groups claim is handled safely.
 * - Filter is a no-op when disabled.
 */
class GroupClaimFilterTest {

    private static final String PRI_GROUP_1 = "aaaaaaaa-0000-0000-0000-000000000001";
    private static final String PRI_GROUP_2 = "aaaaaaaa-0000-0000-0000-000000000002";
    private static final String OTHER_GROUP  = "ffffffff-ffff-ffff-ffff-ffffffffffff";

    private GroupFilterProperties props;
    private GroupClaimFilter filter;

    @BeforeEach
    void setUp() {
        props = new GroupFilterProperties();
        props.setEnabled(true);
        props.setEmitAsRoles(true);
        props.setAllowedGroupIds(List.of(PRI_GROUP_1, PRI_GROUP_2));
        filter = new GroupClaimFilter(props);
    }

    @Test
    void shouldRetainOnlyAllowedGroups() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("groups", new ArrayList<>(List.of(PRI_GROUP_1, OTHER_GROUP)));

        Map<String, Object> result = filter.filter(claims);

        @SuppressWarnings("unchecked")
        List<String> groups = (List<String>) result.get("groups");
        assertEquals(List.of(PRI_GROUP_1), groups,
                "Only PRI group should survive the filter");
    }

    @Test
    void shouldEmitFilteredGroupsAsRoles_whenEmitAsRolesIsTrue() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("groups", new ArrayList<>(List.of(PRI_GROUP_1, PRI_GROUP_2, OTHER_GROUP)));

        Map<String, Object> result = filter.filter(claims);

        @SuppressWarnings("unchecked")
        List<String> roles = (List<String>) result.get("roles");
        assertTrue(roles.contains(PRI_GROUP_1));
        assertTrue(roles.contains(PRI_GROUP_2));
        assertFalse(roles.contains(OTHER_GROUP));
    }

    @Test
    void shouldNotEmitRoles_whenEmitAsRolesIsFalse() {
        props.setEmitAsRoles(false);

        Map<String, Object> claims = new HashMap<>();
        claims.put("groups", new ArrayList<>(List.of(PRI_GROUP_1)));

        Map<String, Object> result = filter.filter(claims);
        assertNull(result.get("roles"), "roles should not be set when emitAsRoles=false");
    }

    @Test
    void shouldHandleMissingGroupsClaim() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("email", "user@example.com");

        Map<String, Object> result = filter.filter(claims);

        @SuppressWarnings("unchecked")
        List<String> groups = (List<String>) result.get("groups");
        assertNotNull(groups);
        assertTrue(groups.isEmpty());
    }

    @Test
    void shouldBeNoOp_whenFilterDisabled() {
        props.setEnabled(false);
        Map<String, Object> claims = new HashMap<>();
        claims.put("groups", new ArrayList<>(List.of(OTHER_GROUP)));

        Map<String, Object> result = filter.filter(claims);

        @SuppressWarnings("unchecked")
        List<String> groups = (List<String>) result.get("groups");
        assertTrue(groups.contains(OTHER_GROUP),
                "Disabled filter should not strip any groups");
    }

    @Test
    void filteredGroups_shouldReturnOnlyAllowedIds() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("groups", new ArrayList<>(List.of(PRI_GROUP_1, OTHER_GROUP)));

        List<String> filtered = filter.filteredGroups(claims);

        assertEquals(1, filtered.size());
        assertEquals(PRI_GROUP_1, filtered.get(0));
    }
}
