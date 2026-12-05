
package edu.wsu.capstone.app.admin;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserRoleService {

    private final JdbcTemplate jdbc;

    public UserRoleService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Data returned for audit history
    public record AuditEntry(
        String action,
        String actor,
        String affectedUser,
        String oldRole,
        String newRole,
        OffsetDateTime at
    ) {}

    // Get all users and their current roles
    public List<UserRoleRow> listUsersWithRoles() {
        return jdbc.query("""
            SELECT u.user_id, u.first_name, u.last_name,
                   u.username, u.email, r.name AS role
            FROM users u
            JOIN roles r ON r.role_id = u.role_id
            ORDER BY u.user_id
            """,
            (rs, rowNum) -> new UserRoleRow(
                rs.getInt("user_id"),
                rs.getString("first_name"),
                rs.getString("last_name"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("role")
            )
        );
    }

    // Get all role names for the role dropdown
    public List<String> listRoleNames() {
    return jdbc.queryForList(
        "SELECT name FROM roles ORDER BY role_id",
        String.class
    );
    }

    // Change a user's role and record the change
    @Transactional
    public void changeRole(
        String actorUsername,
        int targetUserId,
        String newRole
    ) {

        // Find the administrator making the change
        Integer actorId = jdbc.queryForObject(
            "SELECT user_id FROM users WHERE username = ?",
            Integer.class,
            actorUsername
        );

        if (actorId == null) {
            throw new IllegalArgumentException(
                "Administrator not found"
            );
        }

        // Find the target user and their current role
        String oldRole = jdbc.queryForObject("""
            SELECT r.name
            FROM users u
            JOIN roles r ON u.role_id = r.role_id
            WHERE u.user_id = ?
            """,
            String.class,
            targetUserId
        );

        // Check that the requested role exists
        Integer newRoleId = jdbc.queryForObject(
            "SELECT role_id FROM roles WHERE name = ?",
            Integer.class,
            newRole
        );

        if (newRoleId == null) {
            throw new IllegalArgumentException(
                "Invalid role: " + newRole
            );
        }

        // Nothing to change
        if (oldRole.equals(newRole)) {
            return;
        }

        // Prevent administrators from removing their own admin role
        if (actorId == targetUserId
                && oldRole.equals("Admin")
                && !newRole.equals("Admin")) {

            throw new IllegalArgumentException(
                "You cannot remove your own admin role"
            );
        }

        // Update the user's role
        jdbc.update(
            "UPDATE users SET role_id = ? WHERE user_id = ?",
            newRoleId,
            targetUserId
        );

        // Record the change in the audit log
        jdbc.update("""
            INSERT INTO audit_log (
                id,
                action,
                detail,
                actor_user_id,
                target_user_id,
                old_role,
                new_role,
                at
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, NOW())
            """,
            UUID.randomUUID(),
            "ROLE_CHANGED",
            actorUsername + " changed user ID "
                + targetUserId + " from "
                + oldRole + " to " + newRole,
            actorId,
            targetUserId,
            oldRole,
            newRole
        );
    }

    // Retrieve role change history
    public List<AuditEntry> listRoleChanges() {
        return jdbc.query("""
            SELECT
                a.action,
                actor.username AS actor,
                target.username AS affected_user,
                a.old_role,
                a.new_role,
                a.at
            FROM audit_log a
            JOIN users actor
                ON actor.user_id = a.actor_user_id
            JOIN users target
                ON target.user_id = a.target_user_id
            WHERE a.action = 'ROLE_CHANGED'
            ORDER BY a.at DESC
            """,
            (rs, rowNum) -> new AuditEntry(
                rs.getString("action"),
                rs.getString("actor"),
                rs.getString("affected_user"),
                rs.getString("old_role"),
                rs.getString("new_role"),
                rs.getObject("at", OffsetDateTime.class)
            )
        );
    }
}
