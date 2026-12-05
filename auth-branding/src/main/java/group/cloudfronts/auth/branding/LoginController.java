package group.cloudfronts.auth.branding;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Serves {@code GET /login}; Spring Security still handles {@code POST /login}. */
@Controller
public class LoginController {

    private final LoginBrandingResolver resolver;
    private final ObjectProvider<ClientRegistrationRepository> upstreamProviders;

    public LoginController(
            LoginBrandingResolver resolver, ObjectProvider<ClientRegistrationRepository> upstreamProviders) {
        this.resolver = resolver;
        this.upstreamProviders = upstreamProviders;
    }

    @GetMapping("/login")
    public String login(HttpServletRequest request, HttpServletResponse response, Model model) {
        LoginBrandingResolver.Resolved resolved = resolver.resolve(request, response);
        model.addAttribute("brand", resolved.branding());
        model.addAttribute("clientId", resolved.clientId().orElse(null));
        model.addAttribute("branded", resolved.clientId().isPresent());
        model.addAttribute("providers", providers());
        model.addAttribute("error", request.getParameter("error") != null);
        model.addAttribute("loggedOut", request.getParameter("logout") != null);
        return "login";
    }

    /** "Continue with ..." buttons, one per configured upstream provider, in configuration order. */
    private List<Provider> providers() {
        ClientRegistrationRepository repository = upstreamProviders.getIfAvailable();
        List<Provider> providers = new ArrayList<>();
        if (repository instanceof Iterable<?> registrations) {
            for (Object item : registrations) {
                if (item instanceof ClientRegistration registration) {
                    providers.add(new Provider(
                            registration.getRegistrationId(),
                            registration.getClientName(),
                            "/oauth2/authorization/" + registration.getRegistrationId()));
                }
            }
        }
        return providers;
    }

    public record Provider(String id, String name, String href) {}
}
