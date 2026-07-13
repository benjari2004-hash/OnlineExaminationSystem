package com.exam.controller;

import com.exam.dao.ExamDAO;
import com.exam.dao.QuestionDAO;
import com.exam.dao.SubmissionDAO;
import com.exam.model.Exam;
import com.exam.model.Question;
import com.exam.model.Submission;
import com.exam.util.NavigationManager;
import com.exam.util.SessionManager;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ExamReviewController {

    @FXML private ComboBox<String>                 examFilterCombo;
    @FXML private TableView<Submission>            submissionTable;
    @FXML private TableColumn<Submission, Integer> subIdCol;
    @FXML private TableColumn<Submission, String>  subStudentCol;
    @FXML private TableColumn<Submission, String>  subExamCol;
    @FXML private TableColumn<Submission, String>  subTimeCol;
    @FXML private TableColumn<Submission, String>  subScoreCol;
    @FXML private Label    detailStudentLabel;
    @FXML private Label    detailExamLabel;
    @FXML private Button   viewQuestionImagesButton;
    @FXML private TextArea answerTextArea;
    @FXML private ImageView answerImageView;
    @FXML private Label    noImageLabel;
    @FXML private TextField scoreField;
    @FXML private Button   saveScoreButton;
    @FXML private Label    statusLabel;

    private final ExamDAO       examDAO       = new ExamDAO();
    private final SubmissionDAO submissionDAO = new SubmissionDAO();
    private final QuestionDAO   questionDAO   = new QuestionDAO();

    private List<Submission>            allSubmissions = new ArrayList<>();
    private List<Exam>                  allExams       = new ArrayList<>();
    private final Map<String, Integer>  examIdByLabel  = new HashMap<>();

    private static final String ALL_EXAMS_LABEL = "All Exams";

    @FXML
    public void initialize() {
        if (!SessionManager.isAdmin()) {
            NavigationManager.navigateTo("Login.fxml", "Online Examination System — Login");
            return;
        }

        subIdCol.setCellValueFactory(c ->
            new SimpleIntegerProperty(c.getValue().getId()).asObject());
        subStudentCol.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getStudentUsername()));
        subExamCol.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getExamTitle()));
        subTimeCol.setCellValueFactory(c -> {
            var t = c.getValue().getSubmittedAt();
            return new SimpleStringProperty(t != null ? t.toString().replace("T", " ") : "");
        });
        subScoreCol.setCellValueFactory(c -> {
            Integer sc = c.getValue().getScore();
            return new SimpleStringProperty(sc != null ? sc + "%" : "-");
        });

        submissionTable.getSelectionModel().selectedItemProperty().addListener(
            (obs, oldVal, newVal) -> showDetail(newVal));

        loadData();
    }

    private void loadData() {
        setStatus("Loading...");
        Task<LoadResult> task = new Task<>() {
            @Override
            protected LoadResult call() {
                return new LoadResult(examDAO.findAll(), submissionDAO.findAll());
            }
        };
        task.setOnSucceeded(e -> applyLoadResult(task.getValue()));
        task.setOnFailed(e ->
            setStatus("Error loading data: " + task.getException().getMessage()));
        Thread t = new Thread(task, "review-load-data");
        t.setDaemon(true);
        t.start();
    }

    private void applyLoadResult(LoadResult result) {
        allExams       = result.exams;
        allSubmissions = result.submissions;

        examIdByLabel.clear();
        List<String> items = new ArrayList<>();
        items.add(ALL_EXAMS_LABEL);
        for (Exam e : allExams) {
            String label = "[" + e.getId() + "] " + e.getTitle();
            items.add(label);
            examIdByLabel.put(label, e.getId());
        }
        examFilterCombo.setItems(FXCollections.observableArrayList(items));
        examFilterCombo.getSelectionModel().selectFirst();

        submissionTable.setItems(FXCollections.observableArrayList(allSubmissions));
        setStatus(allSubmissions.size() + " submission(s) loaded.");
    }

    @FXML
    public void handleFilterChange() {
        String selected = examFilterCombo.getSelectionModel().getSelectedItem();
        if (selected == null || selected.equals(ALL_EXAMS_LABEL)) {
            submissionTable.setItems(FXCollections.observableArrayList(allSubmissions));
        } else {
            Integer examId = examIdByLabel.get(selected);
            if (examId == null) {
                submissionTable.setItems(FXCollections.observableArrayList(allSubmissions));
            } else {
                List<Submission> filtered = new ArrayList<>();
                for (Submission s : allSubmissions) {
                    if (s.getExamId() == examId) filtered.add(s);
                }
                submissionTable.setItems(FXCollections.observableArrayList(filtered));
            }
        }
        clearDetail();
    }

    @FXML
    public void handleRefresh() {
        loadData();
        clearDetail();
    }

    private void showDetail(Submission s) {
        if (s == null) { clearDetail(); return; }

        detailStudentLabel.setText("Student: " + s.getStudentUsername()
            + "  (ID: " + s.getStudentId() + ")");
        detailExamLabel.setText("Exam: " + s.getExamTitle()
            + "  |  Submitted: "
            + (s.getSubmittedAt() != null
                ? s.getSubmittedAt().toString().replace("T", " ") : "-"));

        viewQuestionImagesButton.setDisable(false);
        answerTextArea.setText(buildAnswerDisplay(s));

        String imagePath = s.getAnswerFilePath();
        if (imagePath != null && !imagePath.isBlank()) {
            File imageFile = new File(imagePath);
            if (imageFile.exists()) {
                try {
                    answerImageView.setImage(new Image(imageFile.toURI().toString()));
                    answerImageView.setVisible(true);
                    noImageLabel.setVisible(false);
                } catch (Exception ex) {
                    answerImageView.setVisible(false);
                    noImageLabel.setText("Could not load image: " + imageFile.getName());
                    noImageLabel.setVisible(true);
                }
            } else {
                answerImageView.setVisible(false);
                noImageLabel.setText("Image file not found: " + imageFile.getName());
                noImageLabel.setVisible(true);
            }
        } else {
            answerImageView.setVisible(false);
            noImageLabel.setText("No image answer submitted.");
            noImageLabel.setVisible(true);
        }

        scoreField.setText(s.getScore() != null ? String.valueOf(s.getScore()) : "");
        saveScoreButton.setDisable(false);
        setStatus("Viewing submission ID: " + s.getId());
    }

    private String buildAnswerDisplay(Submission s) {
        try {
            List<Question> questions = questionDAO.findByExam(s.getExamId());
            if (questions.isEmpty()) {
                return s.getAnswerText() != null ? s.getAnswerText() : "";
            }

            Map<Integer, Character> mcqAnswers = parseAnswers(s.getAnswerText());
            Map<Integer, String>    textAnswerMap = submissionDAO.findTextAnswersBySubmission(s.getId());

            StringBuilder sb = new StringBuilder();
            int mcqCorrect = 0;
            long mcqTotal = questions.stream()
                    .filter(q -> q.getQuestionType() == Question.QuestionType.MCQ).count();

            for (Question q : questions) {
                sb.append("Q").append(q.getQuestionOrder()).append(". ");
                if (q.getImagePath() != null && !q.getImagePath().isBlank()) {
                    sb.append("[Has image] ");
                }
                sb.append(q.getQuestionText()).append("\n");

                if (q.getQuestionType() == Question.QuestionType.MCQ) {
                    char rightOpt   = q.getCorrectOption();
                    Character givenOpt = mcqAnswers.get(q.getId());
                    boolean isCorrect  = givenOpt != null && givenOpt == rightOpt;
                    if (isCorrect) mcqCorrect++;

                    sb.append("   A) ").append(q.getOptionA()).append("\n");
                    sb.append("   B) ").append(q.getOptionB()).append("\n");
                    sb.append("   C) ").append(q.getOptionC()).append("\n");
                    sb.append("   D) ").append(q.getOptionD()).append("\n");
                    sb.append("   Student answered : ")
                      .append(givenOpt != null ? givenOpt : "-").append("\n");
                    sb.append("   Correct answer   : ").append(rightOpt).append("\n");
                    sb.append("   Result           : ")
                      .append(isCorrect ? "CORRECT" : "WRONG").append("\n\n");
                } else {
                    String textAns = textAnswerMap.get(q.getId());
                    sb.append("   Type: Open-Ended\n");
                    sb.append("   Student's answer:\n");
                    if (textAns != null && !textAns.isBlank()) {
                        for (String line : textAns.split("\n")) {
                            sb.append("     ").append(line).append("\n");
                        }
                    } else {
                        sb.append("     (no answer provided)\n");
                    }
                    sb.append("   [Manual grading required]\n\n");
                }
            }

            sb.append("-----------------------------\n");
            if (mcqTotal > 0) {
                sb.append("MCQ Score: ").append(mcqCorrect).append(" / ").append(mcqTotal)
                  .append("  (").append(mcqCorrect * 100 / mcqTotal).append("%)");
            }
            if (mcqTotal < questions.size()) {
                sb.append("\n").append(questions.size() - mcqTotal)
                  .append(" open-ended question(s) require manual grading.");
            }

            return sb.toString();
        } catch (Exception e) {
            return s.getAnswerText() != null ? s.getAnswerText() : "";
        }
    }

    @FXML
    public void handleViewQuestionImages() {
        Submission selected = submissionTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        try {
            List<Question> questions = questionDAO.findByExam(selected.getExamId());
            List<Question> withImages = questions.stream()
                    .filter(q -> q.getImagePath() != null && !q.getImagePath().isBlank()
                                 && new File(q.getImagePath()).exists())
                    .collect(Collectors.toList());

            if (withImages.isEmpty()) {
                new Alert(Alert.AlertType.INFORMATION,
                        "No question images attached to this exam.", ButtonType.OK)
                    .showAndWait();
                return;
            }

            VBox gallery = new VBox(16);
            gallery.setPadding(new Insets(16));

            for (Question q : withImages) {
                VBox card = new VBox(6);
                Label qLabel = new Label("Q" + q.getQuestionOrder() + ": " + q.getQuestionText());
                qLabel.setWrapText(true);
                qLabel.setStyle("-fx-font-weight: bold;");

                ImageView iv = new ImageView(new Image(new File(q.getImagePath()).toURI().toString()));
                iv.setFitWidth(500);
                iv.setPreserveRatio(true);

                card.getChildren().addAll(qLabel, iv);
                gallery.getChildren().add(card);
            }

            ScrollPane scroll = new ScrollPane(gallery);
            scroll.setFitToWidth(true);
            scroll.setPrefSize(560, 500);

            Stage popup = new Stage();
            popup.initOwner(NavigationManager.getStage());
            popup.initModality(Modality.WINDOW_MODAL);
            popup.setTitle("Question Images — " + selected.getExamTitle());
            popup.setScene(new Scene(scroll));
            popup.show();

        } catch (Exception e) {
            setStatus("Could not load question images: " + e.getMessage());
        }
    }

    private Map<Integer, Character> parseAnswers(String raw) {
        Map<Integer, Character> result = new HashMap<>();
        if (raw == null || raw.isBlank()) return result;
        for (String pair : raw.split("\\|")) {
            String[] parts = pair.split(":");
            if (parts.length == 2) {
                try {
                    int  qId = Integer.parseInt(parts[0].trim());
                    char opt = parts[1].trim().charAt(0);
                    result.put(qId, opt);
                } catch (Exception ignored) {}
            }
        }
        return result;
    }

    private void clearDetail() {
        detailStudentLabel.setText("");
        detailExamLabel.setText("");
        viewQuestionImagesButton.setDisable(true);
        answerTextArea.setText("");
        answerImageView.setImage(null);
        answerImageView.setVisible(false);
        noImageLabel.setText("No submission selected.");
        noImageLabel.setVisible(true);
        scoreField.setText("");
        saveScoreButton.setDisable(true);
    }

    @FXML
    public void handleSaveScore() {
        Submission selected = submissionTable.getSelectionModel().getSelectedItem();
        if (selected == null) { setStatus("No submission selected."); return; }

        String input = scoreField.getText().trim();
        if (input.isEmpty()) { setStatus("Please enter a score."); return; }

        try {
            int score = Integer.parseInt(input);
            if (score < 0 || score > 100) {
                setStatus("Invalid score — must be between 0 and 100.");
                return;
            }
            submissionDAO.updateScore(selected.getId(), score);
            new Alert(Alert.AlertType.INFORMATION,
                    "Score " + score + "% saved for " + selected.getStudentUsername() + ".",
                    ButtonType.OK)
                .showAndWait();
            setStatus("Score saved.");
            loadData();
        } catch (NumberFormatException e) {
            setStatus("Invalid score — enter a whole number between 0 and 100.");
        } catch (Exception e) {
            setStatus("Failed to save score: " + e.getMessage());
        }
    }

    @FXML
    public void handleBack() {
        NavigationManager.navigateTo("AdminDashboard.fxml", "Admin Dashboard");
    }

    private void setStatus(String msg) {
        statusLabel.setText(msg);
    }

    private static class LoadResult {
        final List<Exam>       exams;
        final List<Submission> submissions;
        LoadResult(List<Exam> exams, List<Submission> submissions) {
            this.exams       = exams;
            this.submissions = submissions;
        }
    }
}
