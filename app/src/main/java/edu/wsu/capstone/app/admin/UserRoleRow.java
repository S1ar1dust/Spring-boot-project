package edu.wsu.capstone.app.admin;

public record UserRoleRow(
        int userId,
        String firstName,
        String lastName,
        String username,
        String email,
        String role) {}