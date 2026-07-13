package com.exam.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class User {

    private int           id;
    private String        username;
    private String        password;
    private Role          role;
    private LocalDateTime createdAt;

    public User() {}

    public User(int id, String username, String password, Role role, LocalDateTime createdAt) {
        this.id        = id;
        this.username  = username;
        this.password  = password;
        this.role      = role;
        this.createdAt = createdAt;
    }

    public User(String username, String password, Role role) {
        this.id        = 0;
        this.username  = username;
        this.password  = password;
        this.role      = role;
        this.createdAt = null;
    }

    public int           getId()        { return id; }
    public String        getUsername()  { return username; }
    public String        getPassword()  { return password; }
    public Role          getRole()      { return role; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setId(int id)                         { this.id = id; }
    public void setUsername(String username)          { this.username = username; }
    public void setPassword(String password)          { this.password = password; }
    public void setRole(Role role)                    { this.role = role; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return "User{id=" + id
                + ", username='" + username + '\''
                + ", role=" + role
                + ", createdAt=" + createdAt + '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User)) return false;
        return id == ((User) o).id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}