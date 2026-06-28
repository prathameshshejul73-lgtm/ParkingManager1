package com.pms.models;

/**
 * User model - represents a person who can log in
 */
public class User {

    public enum Role {
        ADMIN,
        STAFF
    }

    private int id;
    private String username;
    private String password;
    private String fullName;
    private String email;
    private Role role;

    // Constructors
    public User() {}

    public User(int id, String username, String fullName, String email, Role role) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    @Override
    public String toString() {
        return fullName + " (" + username + ")";
    }
}