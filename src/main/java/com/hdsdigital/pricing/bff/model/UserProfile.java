package com.hdsdigital.pricing.bff.model;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

/**
 * Represents the user profile derived from the Entra ID token.
 *
 * <p>PRI-3136 — Optional claims configured on pricing-bff:
 * {@code email}, {@code preferred_username}, {@code groups}.
 * Groups are filtered to PRI-related security groups and optionally
 * emitted as {@code roles}.
 */
@Serdeable
public record UserProfile(
        String sub,
        String email,
        String preferredUsername,
        String name,
        List<String> groups,
        List<String> roles
) {
    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String sub;
        private String email;
        private String preferredUsername;
        private String name;
        private List<String> groups = List.of();
        private List<String> roles = List.of();

        public Builder sub(String sub) { this.sub = sub; return this; }
        public Builder email(String email) { this.email = email; return this; }
        public Builder preferredUsername(String u) { this.preferredUsername = u; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public Builder groups(List<String> g) { this.groups = g; return this; }
        public Builder roles(List<String> r) { this.roles = r; return this; }

        public UserProfile build() {
            return new UserProfile(sub, email, preferredUsername, name, groups, roles);
        }
    }
}
