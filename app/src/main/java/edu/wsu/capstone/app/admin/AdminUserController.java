package edu.wsu.capstone.app.admin;

import java.security.Principal;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    public record RoleChange(String role) {}

    private final UserRoleService service;

    public AdminUserController(UserRoleService service) {
        this.service = service;
    }

    @GetMapping
    public List<UserRoleRow> list() {
        return service.listUsersWithRoles();
    }

    @GetMapping("/audit")
    public List<UserRoleService.AuditEntry> audit() {
    return service.listRoleChanges();
    }

    @GetMapping("/roles")
    public List<String> roles() {
    return service.listRoleNames();
    }

    @PutMapping("/{userId}/role")
    public ResponseEntity<Void> changeRole(
        @PathVariable int userId,
        @RequestBody RoleChange body,
        Principal principal) {

    service.changeRole(principal.getName(), userId, body.role());

    return ResponseEntity.ok().build();
}
}