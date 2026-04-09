package com.hdsdigital.pricing.bff.filter;

import com.hdsdigital.pricing.bff.config.GroupFilterProperties;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * PRI-3136 — ID token optional claims: group filter.
 *
 * <p>Entra may emit ALL groups the user belongs to in the {@code groups} claim.
 * To avoid over-exposing directory data, this filter retains only group IDs
 * that appear in {@code pricing.security.group-filter.allowed-group-ids}.
 *
 * <p>If {@code emitAsRoles} is {@code true}, the filtered group IDs are also
 * surfaced as {@code roles} in the principal attributes — matching the agreed
 * mapping ("Groups emitted as roles if that is the agreed mapping").
 */
@Singleton
public class GroupClaimFilter {

    private static final Logger LOG = LoggerFactory.getLogger(GroupClaimFilter.class);

    private static final String CLAIM_GROUPS = "groups";
    private static final String CLAIM_ROLES  = "roles";

    private final GroupFilterProperties props;

    public GroupClaimFilter(GroupFilterProperties props) {
        this.props = props;
    }

    /**
     * Returns a filtered + (optionally) roles-augmented copy of {@code rawClaims}.
     *
     * @param rawClaims the JWT claims map from the ID token
     * @return modified, unmodifiable claims map safe for server-side session storage
     */
    public Map<String, Object> filter(Map<String, Object> rawClaims) {
        if (!props.isEnabled()) {
            return rawClaims;
        }

        Set<String> allowedIds = Set.copyOf(props.getAllowedGroupIds());
        List<String> rawGroups = extractStringList(rawClaims.get(CLAIM_GROUPS));

        List<String> filteredGroups = rawGroups.stream()
                .filter(allowedIds::contains)
                .collect(Collectors.toCollection(ArrayList::new));

        LOG.debug("Group filter: raw={} allowedIds={} filtered={}",
                rawGroups.size(), allowedIds.size(), filteredGroups.size());

        // Rebuild map — rawClaims may be immutable
        Map<String, Object> result = new HashMap<>(rawClaims);
        result.put(CLAIM_GROUPS, Collections.unmodifiableList(filteredGroups));

        if (props.isEmitAsRoles()) {
            result.put(CLAIM_ROLES, Collections.unmodifiableList(new ArrayList<>(filteredGroups)));
        }

        return Collections.unmodifiableMap(result);
    }

    /**
     * Convenience: returns the filtered group IDs for a set of raw claims.
     */
    @SuppressWarnings("unchecked")
    public List<String> filteredGroups(Map<String, Object> rawClaims) {
        Object groups = filter(rawClaims).get(CLAIM_GROUPS);
        if (groups instanceof List<?>) {
            return (List<String>) groups;
        }
        return List.of();
    }

    // ── helpers ─────────────────────────────────────────────────────────────

    private static List<String> extractStringList(Object value) {
        if (value == null) {
            return List.of();
        }
        if (value instanceof List<?> list) {
            return list.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .toList();
        }
        return List.of();
    }
}
