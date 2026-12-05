# Per-application sign-in page (oidc.cloudfronts.group)

Every app that signs in through Cloudfronts used to land on the same generic login page.
This module makes the page say **which app is asking and why**: its name, logo, colour and a
one-line purpose, plus "Continue with GitHub / Google / Microsoft / Apple / LinkedIn" when those
upstream providers are configured. Opening `/login` directly, or arriving from an app with no
branding, shows the plain Cloudfronts page.

![Branded login pages](docs/branded-login-pages.png)

| VS Code | iPhone | Python / Jupyter | Direct |
| --- | --- | --- | --- |
| `cfds-vscode` | `cfds-ios` | `cfds-cli` | no app |

## How it works

1. An app sends the browser to `/oauth2/authorize?client_id=cfds-vscode&...`.
2. The user is not signed in, so Spring Security saves that request and redirects to `/login`.
3. `LoginController` (via `LoginBrandingResolver`) reads `client_id` **from the saved request**,
   checks it is a registered client, and renders `templates/login.html` with that client's
   branding. After sign-in the user goes back to the saved authorization request as before.

A `client_id` in the `/login` URL itself is ignored, so a link can't make the page pretend to be
another app. Logos must be site paths or `https:` URLs and colours must be hex, so a bad config
entry can't inject script or CSS.

## Adding an app

Register the client as usual, then add an entry keyed by its `client_id`:

```yaml
cloudfronts:
  branding:
    clients:
      my-notebooks-app:
        name: Shared Notebooks
        purpose: Shared Notebooks is asking to open your team's notebooks.
        logo: /branding/my-notebooks-app.svg   # or an https:// URL
        accent: "#0f766e"
        homepage: https://notebooks.cloudfronts.group
```

Any field can be left out; it falls back to the registered client name, then to the Cloudfronts
defaults. A registered client with no entry at all still shows its `client-name`.

## Dropping it into the existing server

Copy `src/main/java/group/cloudfronts/auth/branding/`, `templates/login.html` and
`static/branding/`, add the `cloudfronts.branding` block to `application.yml`, and in the
existing default `SecurityFilterChain`:

```java
http.formLogin(form -> form.loginPage("/login").permitAll())
    .authorizeHttpRequests(r -> r.requestMatchers("/login", "/branding/**", "/error").permitAll() ...);
// and, if GitHub/Google/... are configured:
http.oauth2Login(oauth -> oauth.loginPage("/login"));
```

The authorization-server chain must send HTML requests to `/login`
(`LoginUrlAuthenticationEntryPoint("/login")`), which is the Spring Authorization Server default.
`SecurityConfig.java` here is a complete example.

## Run and test

```bash
mvn test                       # 10 tests: branding per client, no spoofing, sign-in round trip
mvn spring-boot:run            # http://localhost:9000 ; set CLOUDFRONTS_ISSUER in production
```

Built against Spring Boot 4.2 / Spring Security 7.2, where the authorization server is part of
Spring Security. On Spring Boot 3.x with the separate `spring-security-oauth2-authorization-server`
artifact the `branding` package is unchanged; only `SecurityConfig` uses the 3.x configurer.
