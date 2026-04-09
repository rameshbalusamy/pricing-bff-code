package com.hdsdigital.pricing.bff.config;

import io.micronaut.context.annotation.ConfigurationProperties;

import java.util.List;

/**
 * Config binding for {@code pricing.security.group-filter.*}.
 *
 * <p>PRI-3136 — Optional claims: email, preferred_username, groups.
 * Groups are filtered to PRI-related security group IDs only and optionally
 * emitted as roles so downstream gating uses role checks rather than raw group IDs.
 */
@ConfigurationProperties("pricing.security.group-filter")
public class GroupFilterProperties {

    private boolean enabled = true;
    private boolean emitAsRoles = true;
    private List<String> allowedGroupIds = List.of();

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public boolean isEmitAsRoles() { return emitAsRoles; }
    public void setEmitAsRoles(boolean emitAsRoles) { this.emitAsRoles = emitAsRoles; }

    public List<String> getAllowedGroupIds() { return allowedGroupIds; }
    public void setAllowedGroupIds(List<String> allowedGroupIds) {
        this.allowedGroupIds = allowedGroupIds;
    }
}
