
package edu.wsu.capstone.app.user;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class UserSeeder implements ApplicationRunner {

    private final UsersRepository users;
    private final PasswordEncoder encoder;
    private final JdbcTemplate jdbc;

    public UserSeeder(
            UsersRepository users,
            PasswordEncoder encoder,
            JdbcTemplate jdbc) {
        this.users = users;
        this.encoder = encoder;
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        System.out.println("Starting UserSeeder...");

        seedUser(2, "student", "student",
                "student@gmail.com", "Employee");

        seedUser(3, "accountant", "accountant",
                "accountant@gmail.com", "Accountant");

        seedUser(4, "admin", "admin",
                "admin@gmail.com", "Admin");

        seedAdminRelationships("admin");

        System.out.println("UserSeeder finished.");
    }

    private void seedUser(
            int accountId,
            String username,
            String password,
            String email,
            String role) {

        if (users.findByUsername(username).isPresent()) {
            System.out.println("User already exists: " + username);
            return;
        }

        users.save(new Users(
                accountId,
                "FirstName",
                "LastName",
                username,
                encoder.encode(password),
                email
        ));

        int updated = jdbc.update(
                """
                UPDATE users
                SET role_id = (
                    SELECT role_id FROM roles WHERE name = ?
                )
                WHERE username = ?
                """,
                role,
                username
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Could not assign role " + role + " to " + username
            );
        }

        System.out.println(
                "Created user: " + username + " with role " + role
        );
    }

    private void seedAdminRelationships(String username) {

        // Create the relationship permissions if they don't exist.
        jdbc.update("""
            INSERT INTO relationships (relationship_name, description)
            SELECT permissions.name, 'Access permission'
            FROM (VALUES
                ('Entries'),
                ('Transactions'),
                ('Users'),
                ('Accounts'),
                ('User_Relationships'),
                ('Relationships'),
                ('Audit_Logs')
            ) AS permissions(name)
            WHERE NOT EXISTS (
                SELECT 1
                FROM relationships r
                WHERE r.relationship_name = permissions.name
            )
            """);

        // Give the admin all relationship permissions
        // for their associated legal entity.
        jdbc.update("""
            INSERT INTO user_relationships
                (user_id, relationship_id, entity_id)
            SELECT u.user_id, r.relationship_id, a.entity_id
            FROM users u
            JOIN accounts a ON a.account_id = u.account_id
            CROSS JOIN relationships r
            WHERE u.username = ?
            AND NOT EXISTS (
                SELECT 1
                FROM user_relationships ur
                WHERE ur.user_id = u.user_id
                  AND ur.relationship_id = r.relationship_id
                  AND ur.entity_id = a.entity_id
            )
            """, username);

        System.out.println(
                "Assigned RLS relationships to admin: " + username
        );
    }
}
