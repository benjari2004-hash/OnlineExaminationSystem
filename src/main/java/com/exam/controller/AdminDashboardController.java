package com.exam.controller;

import com.exam.dao.ExamDAO;
import com.exam.dao.SubmissionDAO;
import com.exam.model.Exam;
import com.exam.model.Submission;
import com.exam.util.NavigationManager;
import com.exam.util.SessionManager;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.List;

public class AdminDashboardController {

    @FXML private Label                      welcomeLabel;
    @FXML private TableView<Exam>            examTable;
    @FXML private TableColumn<Exam, Integer> examIdCol;
    @FXML private TableColumn<Exam, String>  examTitleCol;
    @FXML private TableColumn<Exam, String>  examStatusCol;
    @FXML private TableColumn<Exam, Integer> examDurationCol;
    @FXML private TableView<Submission>      submissionTable;
    @FXML private TableColumn<Submission, Integer> subIdCol;
    @FXML private TableColumn<Submission, String>  subStudentCol;
    @FXML private TableColumn<Submission, String>  subExamCol;
    @FXML private TableColumn<Submission, String>  subScoreCol;
    @FXML private Label                      statusLabel;

    private final ExamDAO       examDAO       = new ExamDAO();
    private final SubmissionDAO submissionDAO = new SubmissionDAO();

    @FXML
    public void initialize() {
        // Role-based authorization: only ADMIN users may access this screen.
        if (!SessionManager.isAdmin()) {
            NavigationManager.navigateTo("Login.fxml", "Online Examination System — Login");
            return;
        }

        welcomeLabel.setText("Welcome, " + SessionManager.getCurrentUser().getUsername() + " (Admin)");

        examIdCol.setCellValueFactory(c ->
            new SimpleIntegerProperty(c.getValue().getId()).asObject());
        examTitleCol.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getTitle()));
        examStatusCol.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getStatus().name()));
        examDurationCol.setCellValueFactory(c ->
            new SimpleIntegerProperty(c.getValue().getTimeLimitMinutes()).asObject());

        subIdCol.setCellValueFactory(c ->
            new SimpleIntegerProperty(c.getValue().getId()).asObject());
        subStudentCol.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getStudentUsername()));
        subExamCol.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getExamTitle()));
        subScoreCol.setCellValueFactory(c -> {
            Integer score = c.getValue().getScore();
            return new SimpleStringProperty(score != null ? score + "%" : "Not graded");
        });

        loadExams();
        loadSubmissions();
    }

    private void loadExams() {
        setStatus("Loading exams...");
        Task<List<Exam>> task = new Task<>() {
            @Override protected List<Exam> call() { return examDAO.findAll(); }
        };
        task.setOnSucceeded(e -> {
            List<Exam> exams = task.getValue();
            examTable.setItems(FXCollections.observableArrayList(exams));
            setStatus(exams.size() + " exam(s) loaded.");
        });
        task.setOnFailed(e ->
            setStatus("Could not load exams: " + task.getException().getMessage()));
        Thread t = new Thread(task, "admin-load-exams");
        t.setDaemon(true);
        t.start();
    }

    private void loadSubmissions() {
        Task<List<Submission>> task = new Task<>() {
            @Override protected List<Submission> call() { return submissionDAO.findAll(); }
        };
        task.setOnSucceeded(e ->
            submissionTable.setItems(FXCollections.observableArrayList(task.getValue())));
        task.setOnFailed(e ->
            setStatus("Could not load submissions: " + task.getException().getMessage()));
        Thread t = new Thread(task, "admin-load-submissions");
        t.setDaemon(true);
        t.start();
    }

    @FXML
    public void handleCreateExam() {
        NavigationManager.navigateTo("CreateExam.fxml", "Create Exam");
    }

    @FXML
    public void handleEditExam() {
        Exam selected = examTable.getSelectionModel().getSelectedItem();
        if (selected == null) { setStatus("Select an exam to edit."); return; }
        NavigationManager.setPendingExam(selected);
        NavigationManager.navigateTo("EditExam.fxml", "Edit Exam — " + selected.getTitle());
    }

    @FXML
    public void handlePublishExam() {
        Exam selected = examTable.getSelectionModel().getSelectedItem();
        if (selected == null) { setStatus("Select an exam to publish/unpublish."); return; }
        try {
            // Re-read from the database so the toggle is always based on the
            // authoritative current value, never a stale in-memory object.
            Exam current = examDAO.findById(selected.getId()).orElse(null);
            if (current == null) { setStatus("Exam not found — refreshing."); loadExams(); return; }

            Exam.Status next = current.getStatus() == Exam.Status.PUBLISHED
                    ? Exam.Status.DRAFT
                    : Exam.Status.PUBLISHED;

            examDAO.updateStatus(current.getId(), next);

            // Update the in-memory object immediately so the table cell
            // shows the new status without waiting for the async reload.
            selected.setStatus(next);
            examTable.refresh();

            String action = next == Exam.Status.PUBLISHED ? "published" : "set back to DRAFT";
            new Alert(Alert.AlertType.INFORMATION,
                    "\"" + current.getTitle() + "\" has been " + action + ".",
                    ButtonType.OK)
                .showAndWait();
            setStatus("Exam \"" + current.getTitle() + "\" → " + next.name());
            loadExams();
        } catch (Exception e) {
            setStatus("Failed to update status: " + e.getMessage());
        }
    }

    @FXML
    public void handleDeleteExam() {
        Exam selected = examTable.getSelectionModel().getSelectedItem();
        if (selected == null) { setStatus("Select an exam to delete."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
            "Delete exam \"" + selected.getTitle() + "\"?",
            ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Delete");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    examDAO.delete(selected.getId());
                    setStatus("Exam deleted.");
                    loadExams();
                    loadSubmissions();
                } catch (Exception e) {
                    setStatus("Delete failed: " + e.getMessage());
                }
            }
        });
    }

    @FXML
    public void handleRefreshExams() { loadExams(); }

    @FXML
    public void handleRefreshSubmissions() { loadSubmissions(); }

    @FXML
    public void handleOpenExamReview() {
        NavigationManager.navigateTo("ExamReview.fxml", "Submission Review & Grading");
    }

    @FXML
    public void handleGradeSubmission() {
        Submission selected = submissionTable.getSelectionModel().getSelectedItem();
        if (selected == null) { setStatus("Select a submission to grade."); return; }
        TextInputDialog dialog = new TextInputDialog(
            selected.getScore() != null ? String.valueOf(selected.getScore()) : "");
        dialog.setTitle("Grade Submission");
        dialog.setHeaderText("Student: " + selected.getStudentUsername()
            + "  |  Exam: " + selected.getExamTitle());
        dialog.setContentText("Enter score (0-100):");
        dialog.showAndWait().ifPresent(input -> {
            try {
                int score = Integer.parseInt(input.trim());
                if (score < 0 || score > 100) {
                    setStatus("Invalid score — must be between 0 and 100.");
                    return;
                }
                submissionDAO.updateScore(selected.getId(), score);
                new Alert(Alert.AlertType.INFORMATION,
                        "Score " + score + "% saved for " + selected.getStudentUsername() + ".",
                        ButtonType.OK)
                    .showAndWait();
                setStatus("Score saved: " + score + "%");
                loadSubmissions();
            } catch (NumberFormatException ex) {
                setStatus("Invalid score — enter a whole number between 0 and 100.");
            } catch (Exception ex) {
                setStatus("Failed to save score: " + ex.getMessage());
            }
        });
    }

    @FXML
    public void handleLogout() {
        SessionManager.logout();
        NavigationManager.navigateTo("Login.fxml", "Online Examination System — Login");
    }

    private void setStatus(String msg) {
        statusLabel.setText(msg);
    }
}
