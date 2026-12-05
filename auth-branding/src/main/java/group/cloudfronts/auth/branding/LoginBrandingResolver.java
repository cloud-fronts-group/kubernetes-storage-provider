package group.cloudfronts.auth.branding;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.stereotype.Component;

/**
 * Works out which application the user is signing in to.
 *
 * <p>When an application sends the browser to {@code /oauth2/authorize?client_id=...} and the
 * user is not signed in, Spring Security saves that request and redirects to {@code /login}.
 * The {@code client_id} is read from the saved request only, never from the /login URL, so a
 * link cannot make the page claim to be some other application. It must also be a registered
 * client.
 */
@Component
public class LoginBrandingResolver {

    private final RegisteredClientRepository registeredClients;
    private final BrandingProperties properties;
    private final RequestCache requestCache;

    @Autowired
    public LoginBrandingResolver(RegisteredClientRepository registeredClients, BrandingProperties properties) {
        this(registeredClients, properties, new HttpSessionRequestCache());
    }

    LoginBrandingResolver(
            RegisteredClientRepository registeredClients, BrandingProperties properties, RequestCache requestCache) {
        this.registeredClients = registeredClients;
        this.properties = properties;
        this.requestCache = requestCache;
    }

    /** The branding for this login, and the client it belongs to (empty for the generic page). */
    public Resolved resolve(HttpServletRequest request, HttpServletResponse response) {
        return requestingClient(request, response)
                .map(client -> new Resolved(Optional.of(client.getClientId()), brandingFor(client)))
                .orElseGet(() -> new Resolved(Optional.empty(), properties.defaults()));
    }

    Optional<RegisteredClient> requestingClient(HttpServletRequest request, HttpServletResponse response) {
        SavedRequest saved = requestCache.getRequest(request, response);
        if (saved == null) {
            return Optional.empty();
        }
        String[] ids = saved.getParameterValues("client_id");
        if (ids == null || ids.length != 1 || ids[0].isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(registeredClients.findByClientId(ids[0]));
    }

    private ClientBranding brandingFor(RegisteredClient client) {
        ClientBranding configured = properties.clients().get(client.getClientId());
        // Spring Authorization Server sets the client name to a random id when none is given.
        String registeredName = client.getClientName() == null
                        || client.getClientName().equals(client.getId())
                        || client.getClientName().equals(client.getClientId())
                ? null
                : client.getClientName();
        ClientBranding fromRegistration = new ClientBranding(
                registeredName,
                registeredName == null ? null : registeredName + " is asking you to sign in to Cloudfronts.",
                null,
                null,
                null);
        ClientBranding base = configured == null ? fromRegistration : configured.orElse(fromRegistration);
        return base.orElse(properties.defaults());
    }

    /** Result of {@link #resolve}. */
    public record Resolved(Optional<String> clientId, ClientBranding branding) {}
}
