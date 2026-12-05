package group.cloudfronts.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Stand-alone Cloudfronts authorization server with the per-application login page.
 *
 * <p>The {@code branding} package is the part to copy into an existing Spring Authorization
 * Server; this class and {@link SecurityConfig} show how it is wired in.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class AuthBrandingApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthBrandingApplication.class, args);
    }
}
