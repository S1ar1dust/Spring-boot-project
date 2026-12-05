package edu.wsu.capstone.app.auth;

import edu.wsu.capstone.app.user.Users;
import edu.wsu.capstone.app.user.UsersRepository;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class AuthIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> db =
            new PostgreSQLContainer<>("postgres:17");

    @Autowired
    MockMvc mvc;

    @Autowired
    UsersRepository users;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void seed() {
        users.deleteAll();

        // Find an existing role for the test user.
        // Change "User" if your roles table uses a different name.
        Integer roleId = jdbc.queryForObject(
                "SELECT role_id FROM roles WHERE name = 'Accountant'",
                Integer.class
        );

        assertNotNull(roleId, "User role must exist in the roles table");

        // Create the test user.
        users.save(new Users(
                2,
                "First",
                "Last",
                "demo",
                encoder.encode("TestDemo"),
                "demo@example.com"
        ));

        // Assign the role directly because role_id is managed by SQL,
        // not by JPA (@Column insertable=false, updatable=false).
        jdbc.update(
                "UPDATE users SET role_id = ? WHERE username = ?",
                roleId,
                "demo"
        );
    }

    @Test
    void notLoggedInGets401() throws Exception {
        mvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(
                post("/api/auth/login")
                        .param("username", "demo")
                        .param("password", "TestDemo")
        )
                .andExpect(status().isForbidden())
                .andExpect(unauthenticated());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        Cookie csrfCookie = fetchCsrfCookie();

        mvc.perform(
                post("/api/auth/login")
                        .param("username", "demo")
                        .param("password", "wrong")
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfCookie.getValue())
        )
                .andExpect(status().isUnauthorized())
                .andExpect(unauthenticated());
    }

    @Test
    void loginThenMeThenLogout() throws Exception {
        Cookie loginCsrfCookie = fetchCsrfCookie();

        var login = mvc.perform(
                post("/api/auth/login")
                        .param("username", "demo")
                        .param("password", "TestDemo")
                        .cookie(loginCsrfCookie)
                        .header("X-XSRF-TOKEN", loginCsrfCookie.getValue())
        )
                .andExpect(status().isOk())
                .andExpect(authenticated().withUsername("demo"))
                .andReturn();

        var session = (MockHttpSession) login.getRequest().getSession();

        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("demo"));

        // Spring clears/rotates the CSRF token after authentication.
        // Fetch a fresh token before the state-changing logout request.
        Cookie logoutCsrfCookie = fetchCsrfCookie(session);

        mvc.perform(
                post("/api/auth/logout")
                        .session(session)
                        .cookie(logoutCsrfCookie)
                        .header("X-XSRF-TOKEN", logoutCsrfCookie.getValue())
        )
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isUnauthorized());
    }

    private Cookie fetchCsrfCookie() throws Exception {
        return fetchCsrfCookie(null);
    }

    private Cookie fetchCsrfCookie(MockHttpSession session) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/auth/csrf");

        if (session != null) {
            request.session(session);
        }

        var result = mvc.perform(request)
                .andExpect(status().isOk())
                .andReturn();

        Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");

        assertNotNull(
                cookie,
                "CSRF endpoint should issue an XSRF-TOKEN cookie"
        );

        return cookie;
    }
}