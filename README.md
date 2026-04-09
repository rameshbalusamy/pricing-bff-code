# pricing-bff

**Backend-for-Frontend** — Microsoft Entra ID (Azure AD) confidential Web client  
Epic **PRI-3132** | Sprint 2 | `hdsdigital.atlassian.net`

---

## Architecture overview

```
Browser ──HTTPS──▶  pricing-bff  (port 8080)
                        │  server-side session (no tokens in browser)
                        │  OIDC login via Entra (PRI-3134)
                        │  ID token claims: email, preferred_username, groups (PRI-3136)
                        │  Group filter → roles (PRI-3136)
                        │
                        │  OBO exchange (PRI-3137)
                        ▼
               pricing-svc-csp  (downstream API)
                   scopes: api://pricing-svc-csp/scope.read
                           api://pricing-svc-csp/scope.write
```

---

## Jira story → code mapping

| Story | Title | Where implemented |
|-------|-------|-------------------|
| PRI-3134 | Create Entra app registration for pricing-bff | `application.properties` → `micronaut.security.oauth2.clients.entra` + `MsalClientConfig` |
| PRI-3133 | Grant pricing-bff delegated permissions (Graph + pricing-svc-csp) | `application.properties` → `scopes` list |
| PRI-3135 | Admin consent for pricing-bff delegated permissions | Entra portal step (see below) — no code change needed |
| PRI-3136 | Configure pricing-bff ID token optional claims and group filter | `GroupClaimFilter`, `GroupFilterProperties`, `MeController`, `ShellGatingController` |
| PRI-3137 | Pre-authorize pricing-bff on pricing-svc-csp (OBO client allowlist) | `OboTokenService`, `MsalClientConfig`, `OboProxyController` |
| PRI-3138 | Smoke test — login, logout, OBO to pricing-svc-csp | `HealthController` + manual steps below |

---

## Prerequisites

| Tool | Version |
|------|---------|
| Java | 25 |
| Maven | 3.9+ |
| Micronaut | 4.7.3 |
| MSAL4J | 1.17.1 |

---

## Environment variables (dev)

Set these before running locally. Never commit real values.

```bash
export ENTRA_TENANT_ID=your-tenant-id-guid
export ENTRA_CLIENT_ID=your-pricing-bff-app-client-id-guid
export ENTRA_CLIENT_SECRET=your-client-secret-value
export PRICING_SVC_CSP_URL=http://localhost:8081
export PRI_GROUP_ID_1=your-pri-security-group-1-object-id
export PRI_GROUP_ID_2=your-pri-security-group-2-object-id
```

---

## Build & run

```bash
# Build
./gradlew build -x test

# Run
./gradlew run

# Run tests
./gradlew test
```

---

## Entra app registration steps (PRI-3134)

Perform these once in the Azure portal (or via Terraform/Bicep IaC):

1. **New registration**
   - Display name: `pricing-bff`
   - Supported account types: **Single tenant**
   - Application ID URI: `api://pricing-bff`

2. **Redirect URIs** (Authentication blade)
   - `https://{env}-pricing-bff.hdsupply.net/oauth2/callback` (prod/staging)
   - `http://localhost:8080/oauth2/callback/entra` (dev)

3. **Front-channel logout URL**
   - `https://{env}-pricing-bff.hdsupply.net/logout`

4. **Client secret** (Certificates & secrets blade)
   - Create a secret; copy value immediately into `ENTRA_CLIENT_SECRET`
   - ⚠️ For production use a certificate instead (see Jira spec)

5. **ID tokens** — enable under Authentication blade  
   Access tokens: leave disabled (BFF is not a resource, only a client)

---

## Grant delegated permissions (PRI-3133)

In the **API permissions** blade of `pricing-bff`:

| API | Permission | Type |
|-----|-----------|------|
| Microsoft Graph | openid | Delegated |
| Microsoft Graph | profile | Delegated |
| Microsoft Graph | email | Delegated |
| Microsoft Graph | offline_access | Delegated |
| pricing-svc-csp | scope.read | Delegated |
| pricing-svc-csp | scope.write | Delegated |

> **Note:** `pricing-svc-csp` must expose these scopes first (PRI-3133 is blocked until that exists).

---

## Admin consent (PRI-3135)

After adding all permissions above:

1. Click **"Grant admin consent for {tenant}"** in the API permissions blade.
2. Record who granted consent and when (audit requirement).
3. Verify: no pending consent prompts when signing in with a test user.

---

## ID token optional claims & group filter (PRI-3136)

In the **Token configuration** blade of `pricing-bff`:

1. Add optional claims → **ID token**: `email`, `preferred_username`, `groups`
2. For `groups` claim, set **Group types**: `Security groups` only  
   (avoids over-exposing directory data — limit to PRI-related groups via `allowed-group-ids` in `application.properties`)

Code behaviour:
- `GroupClaimFilter` strips any group not in `pricing.security.group-filter.allowed-group-ids`
- Filtered groups are re-emitted as `roles` in the session principal (configurable)
- `GET /me` returns filtered profile; `GET /shell/gate` returns `allowed: true/false`

---

## OBO pre-authorization (PRI-3137)

On the **pricing-svc-csp** app registration (not pricing-bff):

1. Expose an API → Scopes → ensure `scope.read` and `scope.write` exist
2. **Authorized client applications** → Add `pricing-bff`'s client ID  
   Grant it both `scope.read` and `scope.write`

Without this step, `OboTokenService` will throw `AADSTS65001`.

---

## Smoke test (PRI-3138)

```bash
# 1. Health check (anonymous)
curl http://localhost:8080/health

# 2. Login — open in browser, complete Entra OIDC flow
open http://localhost:8080/login

# 3. /me — requires authenticated session cookie
curl -b cookies.txt http://localhost:8080/me

# 4. Shell gate
curl -b cookies.txt http://localhost:8080/shell/gate

# 5. OBO proxy to pricing-svc-csp
curl -b cookies.txt http://localhost:8080/api/prices/list

# 6. Logout
curl -b cookies.txt http://localhost:8080/logout
```

---

## Endpoints

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/health` | Anonymous | Liveness check (PRI-3138) |
| GET | `/login` | Anonymous | Initiates Entra OIDC flow (PRI-3134) |
| GET | `/logout` | Authenticated | Clears session + Entra logout (PRI-3134) |
| GET | `/me` | Authenticated | User profile from filtered ID token (PRI-3136) |
| GET | `/shell/gate` | Authenticated | PRI group membership gate (PRI-3136) |
| GET | `/api/{path}` | Authenticated | OBO proxy to pricing-svc-csp (PRI-3137) |

---

## Project structure

```
pricing-bff/
├── build.gradle
└── src/
    ├── main/
    │   ├── java/com/hdsdigital/pricing/bff/
    │   │   ├── Application.java
    │   │   ├── config/
    │   │   │   ├── EntraConfigProperties.java   # PRI-3134
    │   │   │   ├── GroupFilterProperties.java   # PRI-3136
    │   │   │   ├── MsalClientConfig.java        # PRI-3137 MSAL4J bean
    │   │   │   └── PricingSvcCspProperties.java # PRI-3137
    │   │   ├── controller/
    │   │   │   ├── HealthController.java        # PRI-3138
    │   │   │   ├── MeController.java            # PRI-3136
    │   │   │   ├── OboProxyController.java      # PRI-3137
    │   │   │   └── ShellGatingController.java   # PRI-3136
    │   │   ├── filter/
    │   │   │   ├── GroupClaimFilter.java        # PRI-3136
    │   │   │   └── OboExceptionHandler.java     # PRI-3137 error handling
    │   │   ├── model/
    │   │   │   ├── OboTokenResult.java
    │   │   │   ├── ShellGateResponse.java
    │   │   │   └── UserProfile.java
    │   │   └── service/
    │   │       ├── OboTokenService.java         # PRI-3137
    │   │       └── UserProfileService.java      # PRI-3136
    │   └── resources/
    │       ├── application.properties                  # All Entra config
    │       └── logback.xml
    └── test/
        └── java/com/hdsdigital/pricing/bff/
            ├── GroupClaimFilterTest.java
            └── UserProfileServiceTest.java
```

---

## Security notes

- Tokens are **never** sent to the browser — server-side session only (PRI-3134)
- Client secret stored via environment variable, not in source (rotate regularly)
- Group over-exposure prevented by `GroupClaimFilter` allowlist (PRI-3136)
- OBO exchange scoped strictly to `scope.read` + `scope.write` — no other resource APIs (PRI-3132 out-of-scope boundary)
