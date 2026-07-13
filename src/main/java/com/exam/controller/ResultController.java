package com.exam.controller;

import com.exam.dao.SubmissionDAO;
import com.exam.model.Submission;
import com.exam.util.NavigationManager;
import com.exam.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.List;

public class ResultController {

    @FXML private Label                           welcomeLabel;
    @FXML private TableView<Submission>           resultTable;
    @FXML private TableColumn<Submission, String> examCol;
    @FXML private TableColumn<Submission, String> scoreCol;
    @FXML private TableColumn<Submission, String> submittedCol;
    @FXML private Label                           summaryLabel;
    @FXML private Label                           statusLabel;

    private final SubmissionDAO submissionDAO = new SubmissionDAO();

    @FXML
    public void initialize() {
        // Role-based authorization: only students view their own results here.
        if (!SessionManager.isStudent()) {
            NavigationManager.navigateTo("Login.fxml", "Online Examination System — Login");
            return;
        }

        welcomeLabel.setText("Results for: " + SessionManager.getCurrentUser().getUsername());

        examCol.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getExamTitle()));
        scoreCol.setCellValueFactory(c -> {
            Integer score = c.getValue().getScore();
            return new SimpleStringProperty(score != null ? score + "%" : "Pending grading");
        });
        submittedCol.setCellValueFactory(c -> {
            var t = c.getValue().getSubmittedAt();
            return new SimpleStringProperty(t != null ? t.toString().replace("T", " ") : "");
        });

        loadResults();
    }

    private void loadResults() {
        if (SessionManager.getCurrentUser() == null) return;
        int studentId = SessionManager.getCurrentUser().getId();
        setStatus("Loading results…");
        Task<List<Submission>> task = new Task<>() {
            @Override
            protected List<Submission> call() {
                return submissionDAO.findByStudent(studentId);
            }
        };
        task.setOnSucceeded(e -> {
            List<Submission> subs = task.getValue();
            resultTable.setItems(FXCollections.observableArrayList(subs));
            long graded  = subs.stream().filter(Submission::isGraded).count();
            long pending = subs.size() - graded;
            summaryLabel.setText("Total: " + subs.size()
                + "  |  Graded: " + graded
                + "  |  Pending: " + pending);
            setStatus(subs.isEmpty() ? "No submissions yet." : subs.size() + " submission(s) found.");
        });
        task.setOnFailed(e ->
            setStatus("Could not load results: " + task.getException().getMessage()));
        Thread t = new Thread(task, "result-load");
        t.setDaemon(true);
        t.start();
    }

    @FXML
    public void handleRefresh() {
        loadResults();
    }

    @FXML
    public void handleBack() {
        NavigationManager.navigateTo("StudentDashboard.fxml", "Student Dashboard");
    }

    private void setStatus(String msg) {
        statusLabel.setText(msg);
    }
}
