package group.cloudfronts.auth.branding;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code cloudfronts.branding.*} in application.yml.
 *
 * <pre>
 * cloudfronts:
 *   branding:
 *     clients:
 *       cfds-vscode:
 *         name: Data Science Storage for VS Code
 *         purpose: VS Code needs your permission to open your notebooks and datasets.
 *         logo: /branding/cfds-vscode.svg
 *         accent: "#007acc"
 * </pre>
 *
 * <p>Keys are OAuth {@code client_id}s. A registered client with no entry still gets its
 * registered client name on the page.
 */
@ConfigurationProperties("cloudfronts.branding")
public record BrandingProperties(ClientBranding defaults, Map<String, ClientBranding> clients) {

    public BrandingProperties {
        defaults = defaults == null
                ? ClientBranding.CLOUDFRONTS
                : defaults.orElse(ClientBranding.CLOUDFRONTS);
        clients = clients == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(clients));
    }
}
