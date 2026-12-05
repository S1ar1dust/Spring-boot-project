
package edu.wsu.capstone.app.auth;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.jdbc.core.JdbcTemplate;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JdbcTemplate jdbc;

    public AuthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Me(int userId, String username, String role) {}

    // Acquire CSRF token from Spring
    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @GetMapping("/me")
    public Me me(Authentication auth) {

        return jdbc.queryForObject(
            """
            SELECT u.user_id, u.username, r.name AS role
            FROM users u
            JOIN roles r ON u.role_id = r.role_id
            WHERE u.username = ?
            """,
            (rs, rowNum) -> new Me(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("role")
            ),
            auth.getName()
        );
    }
}
