package com.exam.dao;

import com.exam.model.Exam;
import com.exam.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ExamDAO {

    public int insert(Exam exam) {
        String sql = "INSERT INTO exams (title, description, question_file_path, " +
                     "time_limit_minutes, status, created_by) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, exam.getTitle());
            ps.setString(2, exam.getDescription());
            ps.setString(3, exam.getQuestionFilePath());
            ps.setInt(4, exam.getTimeLimitMinutes());
            ps.setString(5, exam.getStatus().name());
            ps.setInt(6, exam.getCreatedBy());
            int affected = ps.executeUpdate();
            if (affected == 0) return -1;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            return -1;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert exam: " + exam.getTitle(), e);
        }
    }

    public void update(Exam exam) {
        String sql = "UPDATE exams SET title=?, description=?, question_file_path=?, " +
                     "time_limit_minutes=?, status=? WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, exam.getTitle());
            ps.setString(2, exam.getDescription());
            ps.setString(3, exam.getQuestionFilePath());
            ps.setInt(4, exam.getTimeLimitMinutes());
            ps.setString(5, exam.getStatus().name());
            ps.setInt(6, exam.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update exam id: " + exam.getId(), e);
        }
    }

    public void delete(int id) {
        String sql = "DELETE FROM exams WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete exam id: " + id, e);
        }
    }

    public Optional<Exam> findById(int id) {
        String sql = "SELECT * FROM exams WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find exam by id: " + id, e);
        }
    }

    public List<Exam> findAll() {
        String sql = "SELECT * FROM exams ORDER BY created_at DESC";
        List<Exam> exams = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) exams.add(mapRow(rs));
            return exams;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to retrieve all exams", e);
        }
    }

    public List<Exam> findPublished() {
        String sql = "SELECT * FROM exams WHERE status='PUBLISHED' ORDER BY created_at DESC";
        List<Exam> exams = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) exams.add(mapRow(rs));
            return exams;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to retrieve published exams", e);
        }
    }

    public void updateStatus(int examId, Exam.Status status) {
        String sql = "UPDATE exams SET status=? WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, examId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update status for exam id: " + examId, e);
        }
    }

    private Exam mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        LocalDateTime createdAt = (ts != null) ? ts.toLocalDateTime() : null;
        return new Exam(
            rs.getInt("id"),
            rs.getString("title"),
            rs.getString("description"),
            rs.getString("question_file_path"),
            rs.getInt("time_limit_minutes"),
            Exam.Status.valueOf(rs.getString("status")),
            rs.getInt("created_by"),
            createdAt
        );
    }
}
