# tokensmith

Create and inspect the tokens Authentik issues for your applications. Backend only; Spring Boot service in `apps/api`, built from [kotlin-monorepo-template](https://github.com/ijskoud/kotlin-monorepo-template) (release and deploy work as described there).

## API

Every route needs `Authorization: Bearer <token of the tokensmith front-end>`, except the callback. Swagger UI is at `/`.

| Route | |
|---|---|
| `GET /v1/apps` | the applications you may use |
| `POST /v1/apps/{slug}/tokens/m2m` | machine token; optional body `{"scopes": [...]}` |
| `POST /v1/apps/{slug}/tokens/user` | returns `authorizationUrl`; send the browser there |
| `GET /v1/callback` | Authentik's redirect; forwards to the front-end with `?code=` or `?error=` |
| `POST /v1/tokens/claim` | `{"code": ...}` returns your tokens, once, within a minute |
| `GET /v1/apps/{slug}/history` | last 200 requests (kept 90 days, without tokens) |
| `POST /v1/inspect` | `{"token": ...}` returns header, claims and the signature, expiry and issuer checks |

Without `scopes` you get every scope the application offers. `offline_access` is always removed, so there are no refresh tokens.

## Code layout

In `apps/api`: `api/controller` (HTTP and Swagger docs), `api/facade` (the flow of a request), `api/service` (the rules), `api/models` (`requests`, `responses`, and `inspection` for the token checks), `providers/clients` (Authentik; its `Authentik*` models are split into `responses` and `nested`), `providers/datasource` (history), `util`.

## Set up Authentik

These steps follow Authentik 2026.8.6's source and have **not been run against a live instance yet**.

**Once**

1. Create a service account for this API with a role and an API token. Give the role the global permissions to view groups, applications and OAuth2 providers.
2. Create the provider and application for the tokensmith front-end. Bind the application to the groups that may use tokensmith.
3. Add a scope mapping named `tokensmith_groups` to that provider, and have the front-end request that scope. The default `groups` claim lists only direct groups; this adds the parents, so a team group can be a child of an app's group:

   ```python
   return {"groups": [group.name for group in request.user.all_groups()]}
   ```

`tokensmith-admins` may use every application that has a `tokensmith-<slug>` group.

**Per application**

1. Create the group `tokensmith-<application slug>`. This opts the application in.
2. Give the role **change** permission on this provider only (object permission). Authentik hides the client secret from accounts that can only view it.
3. On the provider, enable the `authorization_code` and `client_credentials` grants and add the strict redirect URI `<PUBLIC_URL>/v1/callback`.
4. If the application has policy bindings, the machine token's account (`ak-<provider name>-client_credentials`, created by the first request) must pass them.

## Configuration

| Variable | |
|---|---|
| `JDBC_URL` | Postgres, credentials included |
| `AUTHENTIK_URL` | the public URL, e.g. `https://auth.home.klrnbk.nl` (token issuers must match it) |
| `AUTHENTIK_API_TOKEN` | token of the service account |
| `OIDC_ISSUER`, `OIDC_CLIENT_ID` | the front-end's provider |
| `PUBLIC_URL` | where the browser reaches this API |
| `FRONTEND_CALLBACK_URL` | front-end page that receives `?code=` |

Run **one replica**: pending logins are held in memory.

## Run it

```bash
docker compose -f local/docker-compose.yml up -d
```

```bash
AUTHENTIK_API_TOKEN=... OIDC_ISSUER=... OIDC_CLIENT_ID=... ./gradlew :apps:api:bootRun
```

`./gradlew build` runs the tests on H2 against a fake Authentik; no Docker needed.

## Not deployed yet

Before the first release, `homelab-gitops/apps/tokensmith/api/` needs the manifests and a Postgres database, and the GitHub repository needs the template's one-time setup.
