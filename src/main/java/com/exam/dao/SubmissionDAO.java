package com.exam.dao;

import com.exam.model.Submission;
import com.exam.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class SubmissionDAO {

    public int insert(Submission submission) {
        String sql = "INSERT INTO submissions (student_id, exam_id, answer_text, answer_image_path) " +
                     "VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, submission.getStudentId());
            ps.setInt(2, submission.getExamId());
            ps.setString(3, submission.getAnswerText());
            ps.setString(4, submission.getAnswerFilePath());
            int affected = ps.executeUpdate();
            if (affected == 0) return -1;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            return -1;
        } catch (SQLException e) {
            throw new RuntimeException(
                "Failed to insert submission for student " + submission.getStudentId() +
                " exam " + submission.getExamId(), e);
        }
    }

    public void updateScore(int submissionId, int score) {
        String sql = "UPDATE submissions SET score=? WHERE submission_id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, score);
            ps.setInt(2, submissionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update score for submission id: " + submissionId, e);
        }
    }

    public Optional<Submission> findByStudentAndExam(int studentId, int examId) {
        String sql = "SELECT s.*, u.username AS student_username, e.title AS exam_title " +
                     "FROM submissions s " +
                     "JOIN users u ON s.student_id = u.user_id " +
                     "JOIN exams e ON s.exam_id = e.id " +
                     "WHERE s.student_id=? AND s.exam_id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, examId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException(
                "Failed to find submission for student " + studentId + " exam " + examId, e);
        }
    }

    public List<Submission> findByStudent(int studentId) {
        String sql = "SELECT s.*, u.username AS student_username, e.title AS exam_title " +
                     "FROM submissions s " +
                     "JOIN users u ON s.student_id = u.user_id " +
                     "JOIN exams e ON s.exam_id = e.id " +
                     "WHERE s.student_id=? ORDER BY s.submit_time DESC";
        List<Submission> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find submissions for student id: " + studentId, e);
        }
    }

    public List<Submission> findByExam(int examId) {
        String sql = "SELECT s.*, u.username AS student_username, e.title AS exam_title " +
                     "FROM submissions s " +
                     "JOIN users u ON s.student_id = u.user_id " +
                     "JOIN exams e ON s.exam_id = e.id " +
                     "WHERE s.exam_id=? ORDER BY s.submit_time DESC";
        List<Submission> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find submissions for exam id: " + examId, e);
        }
    }

    public List<Submission> findAll() {
        String sql = "SELECT s.*, u.username AS student_username, e.title AS exam_title " +
                     "FROM submissions s " +
                     "JOIN users u ON s.student_id = u.user_id " +
                     "JOIN exams e ON s.exam_id = e.id " +
                     "ORDER BY s.submit_time DESC";
        List<Submission> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to retrieve all submissions", e);
        }
    }

    public boolean hasSubmitted(int studentId, int examId) {
        String sql = "SELECT 1 FROM submissions WHERE student_id=? AND exam_id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, examId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException(
                "Failed to check submission for student " + studentId + " exam " + examId, e);
        }
    }

    /**
     * Saves open-ended text answers for a submission into submission_text_answers.
     * Each entry maps question_id → student's typed answer.
     */
    public void insertTextAnswers(int submissionId, Map<Integer, String> textAnswers) {
        if (textAnswers == null || textAnswers.isEmpty()) return;
        String sql = "INSERT INTO submission_text_answers (submission_id, question_id, text_answer) "
                   + "VALUES (?, ?, ?) "
                   + "ON DUPLICATE KEY UPDATE text_answer = VALUES(text_answer)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Map.Entry<Integer, String> entry : textAnswers.entrySet()) {
                ps.setInt(1, submissionId);
                ps.setInt(2, entry.getKey());
                ps.setString(3, entry.getValue());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert text answers for submission " + submissionId, e);
        }
    }

    /**
     * Returns open-ended text answers for a submission, keyed by question_id.
     * Returns an empty map silently if the table does not exist yet (pre-Phase 3 database).
     */
    public Map<Integer, String> findTextAnswersBySubmission(int submissionId) {
        String sql = "SELECT question_id, text_answer FROM submission_text_answers WHERE submission_id = ?";
        Map<Integer, String> result = new HashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, submissionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getInt("question_id"), rs.getString("text_answer"));
                }
            }
        } catch (SQLException ignored) {
            // Table may not exist on pre-Phase 3 databases; return empty map safely.
        }
        return result;
    }

    private Submission mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("submit_time");
        LocalDateTime submittedAt = (ts != null) ? ts.toLocalDateTime() : null;

        Submission s = new Submission(
            rs.getInt("submission_id"),
            rs.getInt("student_id"),
            rs.getInt("exam_id"),
            rs.getString("answer_text"),
            rs.getString("answer_image_path"),
            submittedAt,
            (Integer) rs.getObject("score")
        );

        try { s.setStudentUsername(rs.getString("student_username")); }
        catch (SQLException ignored) {}

        try { s.setExamTitle(rs.getString("exam_title")); }
        catch (SQLException ignored) {}

        return s;
    }
}