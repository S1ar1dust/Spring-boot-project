package edu.wsu.capstone.app.user;

import jakarta.persistence.*;
import java.time.Instant;

// User Entity for linking data from User table in postgres to the program
@Entity
@Table(name = "Users")
public class Users {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) 
    private int userId;

    @Column(name = "account_id", nullable = false)
    private int accountId;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false) 
    private String password;

    @Column(nullable = false)
    private String email;

    @Column(name = "role_id")
    private Integer roleId;

    @Column(name = "created_at", nullable = false)
    private Instant at = Instant.now();

    protected Users() {}
    public Users(int accountId, String firstName, String lastName, String username, String password, String email) {
        this.accountId = accountId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.username = username;
        this.password = password;
        this.email = email;
    }

    public int getUserId() { return userId; }
    public int getAccountId() { return accountId; }
    public String getFirstname() { return firstName; }
    public String getLastName() { return lastName; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getEmail() { return email; }
    public Integer getRoleId() { return roleId; }    
    public Instant getCreatedAt() { return at; }
}
