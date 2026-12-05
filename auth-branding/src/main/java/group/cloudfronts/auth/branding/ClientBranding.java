package group.cloudfronts.auth.branding;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * How the login page presents one application.
 *
 * @param name     what the user knows the application as, e.g. "Data Science Storage for VS Code"
 * @param purpose  one sentence on why this application needs them to sign in
 * @param logo     image URL: a path under {@code /branding/} or an {@code https:} URL
 * @param accent   brand colour as {@code #rgb} or {@code #rrggbb}
 * @param homepage where "Learn more" links to; optional
 */
public record ClientBranding(String name, String purpose, String logo, String accent, String homepage) {

    private static final Pattern HEX_COLOUR = Pattern.compile("#(?:[0-9a-fA-F]{3}){1,2}");

    /** Used when the application is unknown, or when the user opened /login directly. */
    public static final ClientBranding CLOUDFRONTS = new ClientBranding(
            "Cloudfronts",
            "Sign in to your Cloudfronts account.",
            "/branding/cloudfronts.svg",
            "#2563eb",
            "https://cloudfronts.group");

    public ClientBranding {
        name = blankToNull(name);
        purpose = blankToNull(purpose);
        logo = safeUrl(logo, true);
        homepage = safeUrl(homepage, false);
        accent = accent == null || !HEX_COLOUR.matcher(accent.strip()).matches()
                ? null
                : accent.strip().toLowerCase(Locale.ROOT);
    }

    /** Fills every field this branding leaves empty from {@code fallback}. */
    public ClientBranding orElse(ClientBranding fallback) {
        return new ClientBranding(
                name != null ? name : fallback.name(),
                purpose != null ? purpose : fallback.purpose(),
                logo != null ? logo : fallback.logo(),
                accent != null ? accent : fallback.accent(),
                homepage != null ? homepage : fallback.homepage());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    /**
     * Keeps only https URLs (and, for images, site-relative paths), so a misconfigured
     * entry can never put a {@code javascript:} or {@code data:} URL on the login page.
     */
    private static String safeUrl(String value, boolean allowRelative) {
        String url = blankToNull(value);
        if (url == null) {
            return null;
        }
        if (allowRelative && url.startsWith("/") && !url.startsWith("//")) {
            return url;
        }
        try {
            URI uri = URI.create(url);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null ? url : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
