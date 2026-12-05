package group.cloudfronts.auth;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"spring.security.user.name=ada@example.org", "spring.security.user.password=pw"})
@AutoConfigureMockMvc
class LoginPageTest {

    @Autowired
    MockMvc mvc;

    /** Starts an authorization request the way a public PKCE client does; returns its session. */
    private MockHttpSession authorize(String clientId, String redirectUri) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/oauth2/authorize")
                        .session(session)
                        .accept(MediaType.TEXT_HTML)
                        .queryParam("response_type", "code")
                        .queryParam("client_id", clientId)
                        .queryParam("redirect_uri", redirectUri)
                        .queryParam("scope", "openid profile email")
                        .queryParam("state", "s1")
                        .queryParam("code_challenge", "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM")
                        .queryParam("code_challenge_method", "S256"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        return session;
    }

    @Test
    void vscodeSignInShowsVsCodeBranding() throws Exception {
        MockHttpSession session = authorize("cfds-vscode", "vscode://cloudfronts.cfds/auth");
        mvc.perform(get("/login").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sign in to continue to")))
                .andExpect(content().string(containsString("Data Science Storage for VS Code")))
                .andExpect(content().string(containsString("VS Code is asking to open your notebooks")))
                .andExpect(content().string(containsString("/branding/cfds-vscode.svg")))
                .andExpect(content().string(containsString("--accent: #007acc")))
                .andExpect(content().string(containsString("<code>cfds-vscode</code>")));
    }

    @Test
    void eachAppGetsItsOwnPage() throws Exception {
        MockHttpSession ios = authorize("cfds-ios", "groups.cloudfronts.datascientist:/oauth2/callback");
        mvc.perform(get("/login").session(ios))
                .andExpect(content().string(containsString("Cloudfronts Files for iPhone")))
                .andExpect(content().string(not(containsString("VS Code"))));

        MockHttpSession cli = authorize("cfds-cli", "http://127.0.0.1:53682/callback");
        mvc.perform(get("/login").session(cli))
                .andExpect(content().string(containsString("Data Science Storage for Python")))
                .andExpect(content().string(containsString("--accent: #7c3aed")));
    }

    @Test
    void openingLoginDirectlyShowsTheGenericPage() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sign in to your Cloudfronts account.")))
                .andExpect(content().string(not(containsString("Sign in to continue to"))));
    }

    @Test
    void clientIdInTheLoginUrlIsIgnored() throws Exception {
        mvc.perform(get("/login").param("client_id", "cfds-vscode"))
                .andExpect(content().string(not(containsString("Data Science Storage for VS Code"))));
    }

    @Test
    void signingInReturnsToTheApplicationsAuthorizationRequest() throws Exception {
        MockHttpSession session = authorize("cfds-vscode", "vscode://cloudfronts.cfds/auth");
        mvc.perform(post("/login")
                        .session(session)
                        .with(csrf())
                        .param("username", "ada@example.org")
                        .param("password", "pw"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith("http://localhost/oauth2/authorize?")))
                .andExpect(header().string("Location", containsString("client_id=cfds-vscode")));
    }

    @Test
    void wrongPasswordKeepsTheBranding() throws Exception {
        MockHttpSession session = authorize("cfds-vscode", "vscode://cloudfronts.cfds/auth");
        mvc.perform(post("/login")
                        .session(session)
                        .with(csrf())
                        .param("username", "ada@example.org")
                        .param("password", "nope"))
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(get("/login").param("error", "").session(session))
                .andExpect(content().string(containsString("don't match")))
                .andExpect(content().string(containsString("Data Science Storage for VS Code")));
    }
}
