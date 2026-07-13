package com.exam.dao;

import com.exam.model.Role;
import com.exam.model.User;
import com.exam.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDAO {

    // The database.sql schema uses "user_id" as the primary key.
    // There is no "id" column and no "created_at" column.
    // All queries here match the actual table structure exactly.

    public Optional<User> findByUsername(String username) {
        String sql = "SELECT user_id, username, password, role "
                   + "FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            logSQLException("findByUsername failed for: " + username, e);
            throw new RuntimeException("findByUsername failed for: " + username, e);
        }
    }

    public Optional<User> findById(int id) {
        String sql = "SELECT user_id, username, password, role "
                   + "FROM users WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            logSQLException("findById failed for id: " + id, e);
            throw new RuntimeException("findById failed for id: " + id, e);
        }
    }

    public List<User> findAllStudents() {
        String sql = "SELECT user_id, username, password, role "
                   + "FROM users WHERE role = 'STUDENT' ORDER BY username";
        List<User> users = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) users.add(mapRow(rs));
            return users;
        } catch (SQLException e) {
            logSQLException("findAllStudents failed", e);
            throw new RuntimeException("findAllStudents failed", e);
        }
    }

    public int insert(User user) {
        String sql = "INSERT INTO users (username, password, role) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPassword());
            ps.setString(3, user.getRole().name());
            int affected = ps.executeUpdate();
            if (affected == 0) return -1;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            return -1;
        } catch (SQLException e) {
            logSQLException("insert failed for user: " + user.getUsername(), e);
            throw new RuntimeException("insert failed for user: " + user.getUsername(), e);
        }
    }

    public void updatePassword(int userId, String hashedPassword) {
        String sql = "UPDATE users SET password = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hashedPassword);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            logSQLException("updatePassword failed for user_id: " + userId, e);
            throw new RuntimeException("updatePassword failed for user_id: " + userId, e);
        }
    }

    public boolean usernameExists(String username) {
        String sql = "SELECT 1 FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            logSQLException("usernameExists failed for: " + username, e);
            throw new RuntimeException("usernameExists failed for: " + username, e);
        }
    }

    // Maps ResultSet to User using "user_id" (not "id").
    // createdAt is always null — the table has no created_at column.
    private User mapRow(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("password"),
                Role.valueOf(rs.getString("role")),
                null
        );
    }

    private void logSQLException(String message, SQLException e) {
        System.err.println("=== DAO ERROR: " + message + " ===");
        SQLException current = e;
        while (current != null) {
            System.err.println("  Message   : " + current.getMessage());
            System.err.println("  SQLState  : " + current.getSQLState());
            System.err.println("  ErrorCode : " + current.getErrorCode());
            current = current.getNextException();
        }
        e.printStackTrace();
    }
}