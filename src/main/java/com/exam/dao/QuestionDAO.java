package com.exam.dao;

import com.exam.model.Question;
import com.exam.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class QuestionDAO {

    public int insert(Question q) {
        String sql = "INSERT INTO questions "
                   + "(exam_id, question_text, option_a, option_b, option_c, option_d, "
                   + "correct_option, question_order, question_type, image_path) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindQuestion(ps, q);
            int affected = ps.executeUpdate();
            if (affected == 0) return -1;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            return -1;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert question for exam " + q.getExamId(), e);
        }
    }

    /**
     * Updates every field of an existing question identified by its id.
     * Preserving the id keeps submission answer keys (questionId:option) valid.
     */
    public void update(Question q) {
        String sql = "UPDATE questions SET exam_id=?, question_text=?, option_a=?, option_b=?, "
                   + "option_c=?, option_d=?, correct_option=?, question_order=?, "
                   + "question_type=?, image_path=? WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindQuestion(ps, q);
            ps.setInt(11, q.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update question id: " + q.getId(), e);
        }
    }

    public List<Question> findByExam(int examId) {
        String sql = "SELECT * FROM questions WHERE exam_id = ? ORDER BY question_order ASC";
        List<Question> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find questions for exam " + examId, e);
        }
    }

    public void deleteByExam(int examId) {
        String sql = "DELETE FROM questions WHERE exam_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, examId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete questions for exam " + examId, e);
        }
    }

    /** Deletes a single question by its primary key. Used during selective exam edits. */
    public void deleteById(int id) {
        String sql = "DELETE FROM questions WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete question id: " + id, e);
        }
    }

    public int countByExam(int examId) {
        String sql = "SELECT COUNT(*) FROM questions WHERE exam_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count questions for exam " + examId, e);
        }
    }

    // Shared param binder for insert (params 1-10) and update (params 1-10, id is 11).
    private void bindQuestion(PreparedStatement ps, Question q) throws SQLException {
        ps.setInt(1, q.getExamId());
        ps.setString(2, q.getQuestionText());
        ps.setString(3, q.getOptionA() != null ? q.getOptionA() : "");
        ps.setString(4, q.getOptionB() != null ? q.getOptionB() : "");
        ps.setString(5, q.getOptionC() != null ? q.getOptionC() : "");
        ps.setString(6, q.getOptionD() != null ? q.getOptionD() : "");
        ps.setString(7, String.valueOf(q.getCorrectOption()));
        ps.setInt(8, q.getQuestionOrder());
        ps.setString(9, q.getQuestionType() != null ? q.getQuestionType().name() : "MCQ");
        ps.setString(10, q.getImagePath());
    }

    private Question mapRow(ResultSet rs) throws SQLException {
        Question q = new Question(
            rs.getInt("id"),
            rs.getInt("exam_id"),
            rs.getString("question_text"),
            rs.getString("option_a"),
            rs.getString("option_b"),
            rs.getString("option_c"),
            rs.getString("option_d"),
            rs.getString("correct_option").charAt(0),
            rs.getInt("question_order")
        );
        // question_type and image_path were added in Phase 3.
        // The try/catch ensures backward compat if the migration hasn't run yet.
        try {
            String typeStr = rs.getString("question_type");
            q.setQuestionType(typeStr != null
                    ? Question.QuestionType.valueOf(typeStr)
                    : Question.QuestionType.MCQ);
        } catch (SQLException | IllegalArgumentException ignored) {
            q.setQuestionType(Question.QuestionType.MCQ);
        }
        try {
            q.setImagePath(rs.getString("image_path"));
        } catch (SQLException ignored) {}
        return q;
    }
}
