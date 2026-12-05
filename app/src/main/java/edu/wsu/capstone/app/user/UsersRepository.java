package edu.wsu.capstone.app.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import org.springframework.data.jpa.repository.NativeQuery;

public interface UsersRepository extends JpaRepository<Users, Integer> {
    // Method to search for user in Users with their username
    Optional<Users> findByUsername(String username);

    // Returns the role name ("Admin", "Accountant" or "Employee") for a username
    @Query(value = """
            select r.name from roles r
            join users u on u.role_id = r.role_id
            where u.username = :username
            """, nativeQuery = true)
    String findRoleNameByUsername(@Param("username") String username);

    // Method to get userId in User by using their unqiue username
    @NativeQuery("SELECT user_id FROM Users WHERE username = :username LIMIT 1")
    Integer getUserIdByUsername(@Param("username") String username);
}