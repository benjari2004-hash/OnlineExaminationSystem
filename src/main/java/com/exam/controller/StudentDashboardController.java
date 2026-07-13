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

public class StudentDashboardController {

    @FXML private Label welcomeLabel;

    @FXML private TableView<Exam>            examTable;
    @FXML private TableColumn<Exam, Integer> examIdCol;
    @FXML private TableColumn<Exam, String>  examTitleCol;
    @FXML private TableColumn<Exam, String>  examDescCol;
    @FXML private TableColumn<Exam, Integer> examDurationCol;

    @FXML private TableView<Submission>           resultTable;
    @FXML private TableColumn<Submission, String> resExamCol;
    @FXML private TableColumn<Submission, String> resScoreCol;
    @FXML private TableColumn<Submission, String> resTimeCol;

    @FXML private Label statusLabel;

    private final ExamDAO       examDAO       = new ExamDAO();
    private final SubmissionDAO submissionDAO = new SubmissionDAO();

    @FXML
    public void initialize() {
        if (SessionManager.getCurrentUser() == null) {
            NavigationManager.navigateTo("Login.fxml", "Online Examination System — Login");
            return;
        }

        welcomeLabel.setText("Welcome, " + SessionManager.getCurrentUser().getUsername());

        examIdCol.setCellValueFactory(c ->
            new SimpleIntegerProperty(c.getValue().getId()).asObject());
        examTitleCol.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getTitle()));
        examDescCol.setCellValueFactory(c -> {
            String desc = c.getValue().getDescription();
            return new SimpleStringProperty(desc != null ? desc : "");
        });
        examDurationCol.setCellValueFactory(c ->
            new SimpleIntegerProperty(c.getValue().getTimeLimitMinutes()).asObject());

        resExamCol.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getExamTitle()));
        resScoreCol.setCellValueFactory(c -> {
            Integer score = c.getValue().getScore();
            return new SimpleStringProperty(score != null ? String.valueOf(score) : "Pending");
        });
        resTimeCol.setCellValueFactory(c -> {
            var t = c.getValue().getSubmittedAt();
            return new SimpleStringProperty(t != null ? t.toString().replace("T", " ") : "");
        });

        loadExams();
        loadResults();
    }

    private void loadExams() {
        setStatus("Loading available exams...");
        Task<List<Exam>> task = new Task<>() {
            @Override protected List<Exam> call() { return examDAO.findPublished(); }
        };
        task.setOnSucceeded(e -> {
            List<Exam> exams = task.getValue();
            examTable.setItems(FXCollections.observableArrayList(exams));
            setStatus(exams.isEmpty()
                    ? "No exams available yet."
                    : exams.size() + " exam(s) available.");
        });
        task.setOnFailed(e ->
            setStatus("Could not load exams: " + task.getException().getMessage()));
        Thread t = new Thread(task, "student-load-exams");
        t.setDaemon(true);
        t.start();
    }

    private void loadResults() {
        if (SessionManager.getCurrentUser() == null) return;
        int studentId = SessionManager.getCurrentUser().getId();
        Task<List<Submission>> task = new Task<>() {
            @Override protected List<Submission> call() {
                return submissionDAO.findByStudent(studentId);
            }
        };
        task.setOnSucceeded(e ->
            resultTable.setItems(FXCollections.observableArrayList(task.getValue())));
        task.setOnFailed(e ->
            setStatus("Could not load results: " + task.getException().getMessage()));
        Thread t = new Thread(task, "student-load-results");
        t.setDaemon(true);
        t.start();
    }

    @FXML
    public void handleStartExam() {
        if (SessionManager.getCurrentUser() == null) {
            NavigationManager.navigateTo("Login.fxml", "Online Examination System — Login");
            return;
        }

        if (SessionManager.isInExam()) {
            Exam active = SessionManager.getActiveExam();
            new Alert(Alert.AlertType.WARNING,
                    "You have an exam in progress: \"" + active.getTitle() + "\".\n"
                    + "You must submit that exam before starting another.",
                    ButtonType.OK)
                .showAndWait();
            NavigationManager.setPendingExam(active);
            NavigationManager.navigateTo("ExamTaking.fxml", "Exam — " + active.getTitle());
            return;
        }

        Exam selected = examTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setStatus("Select an exam to start.");
            return;
        }

        try {
            Exam fresh = examDAO.findById(selected.getId()).orElse(null);
            if (fresh == null || fresh.getStatus() != Exam.Status.PUBLISHED) {
                new Alert(Alert.AlertType.WARNING,
                        "\"" + selected.getTitle() + "\" is no longer available.",
                        ButtonType.OK)
                    .showAndWait();
                loadExams();
                return;
            }
            selected = fresh;
        } catch (Exception e) {
            setStatus("Could not verify exam availability. Please try again.");
            return;
        }

        int studentId = SessionManager.getCurrentUser().getId();

        try {
            if (submissionDAO.hasSubmitted(studentId, selected.getId())) {
                new Alert(Alert.AlertType.INFORMATION,
                        "You have already completed \"" + selected.getTitle() + "\".\n"
                        + "Each exam may only be attempted once.",
                        ButtonType.OK)
                    .showAndWait();
                setStatus("Exam already completed.");
                return;
            }
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR,
                    "Could not verify attempt status. Please try again.",
                    ButtonType.OK)
                .showAndWait();
            return;
        }

        SessionManager.startExam(selected);
        NavigationManager.setPendingExam(selected);
        NavigationManager.navigateTo("ExamTaking.fxml", "Exam — " + selected.getTitle());
    }

    @FXML
    public void handleViewResults() {
        NavigationManager.navigateTo("Result.fxml", "My Results");
    }

    @FXML
    public void handleRefresh() {
        loadExams();
        loadResults();
        setStatus("Refreshed.");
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
