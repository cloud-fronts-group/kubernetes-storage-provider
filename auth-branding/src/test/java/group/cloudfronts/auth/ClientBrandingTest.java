package group.cloudfronts.auth;

import static org.assertj.core.api.Assertions.assertThat;

import group.cloudfronts.auth.branding.BrandingProperties;
import group.cloudfronts.auth.branding.ClientBranding;
import group.cloudfronts.auth.branding.LoginBrandingResolver;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.InMemoryRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;

class ClientBrandingTest {

    @Test
    void unsafeValuesAreDropped() {
        ClientBranding b = new ClientBranding(
                " App ", "", "javascript:alert(1)", "red;background:url(x)", "http://example.org");
        assertThat(b.name()).isEqualTo("App");
        assertThat(b.purpose()).isNull();
        assertThat(b.logo()).isNull();
        assertThat(b.accent()).isNull();
        assertThat(b.homepage()).isNull();

        ClientBranding ok = new ClientBranding("A", "B", "https://cdn.example.org/a.png", "#ABC", "https://x.org");
        assertThat(ok.logo()).isEqualTo("https://cdn.example.org/a.png");
        assertThat(ok.accent()).isEqualTo("#abc");
        assertThat(new ClientBranding(null, null, "//evil.example/a.png", null, null).logo()).isNull();
    }

    private static RegisteredClient client(String id, String name) {
        RegisteredClient.Builder b = RegisteredClient.withId("id-" + id)
                .clientId(id)
                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("https://app.example.org/cb")
                .scope("openid");
        if (name != null) {
            b.clientName(name);
        }
        return b.build();
    }

    private static LoginBrandingResolver.Resolved resolveWithSavedClientId(String clientId) {
        var repo = new InMemoryRegisteredClientRepository(
                client("notebooks", "Shared Notebooks"), client("bare", null));
        var props = new BrandingProperties(null, Map.of("bare", new ClientBranding(null, null, null, "#123456", null)));
        var resolver = new LoginBrandingResolver(repo, props);
        var request = new MockHttpServletRequest("GET", "/oauth2/authorize");
        request.setParameter("client_id", clientId);
        var response = new MockHttpServletResponse();
        new HttpSessionRequestCache().saveRequest(request, response);
        var login = new MockHttpServletRequest("GET", "/login");
        login.setSession(request.getSession());
        return resolver.resolve(login, response);
    }

    @Test
    void registeredClientWithoutBrandingUsesItsRegisteredName() {
        var r = resolveWithSavedClientId("notebooks");
        assertThat(r.clientId()).contains("notebooks");
        assertThat(r.branding().name()).isEqualTo("Shared Notebooks");
        assertThat(r.branding().purpose()).contains("Shared Notebooks is asking you to sign in");
        assertThat(r.branding().accent()).isEqualTo(ClientBranding.CLOUDFRONTS.accent());
    }

    @Test
    void partialBrandingFallsBackToDefaultsForTheRest() {
        var r = resolveWithSavedClientId("bare");
        assertThat(r.branding().accent()).isEqualTo("#123456");
        assertThat(r.branding().name()).isEqualTo("Cloudfronts");
    }

    @Test
    void unregisteredClientGetsTheGenericPage() {
        var r = resolveWithSavedClientId("not-a-client");
        assertThat(r.clientId()).isEmpty();
        assertThat(r.branding()).isEqualTo(ClientBranding.CLOUDFRONTS);
    }
}
