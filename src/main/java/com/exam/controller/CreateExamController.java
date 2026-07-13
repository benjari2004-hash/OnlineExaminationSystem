package com.exam.controller;

import com.exam.dao.ExamDAO;
import com.exam.dao.QuestionDAO;
import com.exam.model.Exam;
import com.exam.model.Question;
import com.exam.util.FileHandler;
import com.exam.util.NavigationManager;
import com.exam.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.concurrent.Task;
import javafx.scene.layout.VBox;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class CreateExamController {

    @FXML private TextField  titleField;
    @FXML private TextArea   descriptionArea;
    @FXML private TextField  durationField;
    @FXML private Label      questionFileLabel;
    @FXML private Label      statusLabel;
    @FXML private Button     saveButton;

    @FXML private TextArea          questionTextField;
    @FXML private TextField         optionAField;
    @FXML private TextField         optionBField;
    @FXML private TextField         optionCField;
    @FXML private TextField         optionDField;
    @FXML private ChoiceBox<String> correctOptionBox;
    @FXML private ChoiceBox<String> questionTypeBox;
    @FXML private VBox              mcqFieldsBox;
    @FXML private Button            chooseQImageButton;
    @FXML private Label             questionImageLabel;
    @FXML private ListView<String>  questionListView;
    @FXML private Button            addQuestionButton;
    @FXML private Button            removeQuestionButton;

    private final ExamDAO     examDAO     = new ExamDAO();
    private final QuestionDAO questionDAO = new QuestionDAO();

    private File selectedQuestionFile;
    private File pendingQuestionImage;

    private final List<Question>         pendingQuestions  = new ArrayList<>();
    private final ObservableList<String> questionSummaries = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        if (!SessionManager.isAdmin()) {
            NavigationManager.navigateTo("Login.fxml", "Online Examination System — Login");
            return;
        }

        statusLabel.setText("");
        correctOptionBox.setItems(FXCollections.observableArrayList("A", "B", "C", "D"));
        correctOptionBox.getSelectionModel().selectFirst();

        questionTypeBox.setItems(FXCollections.observableArrayList("MCQ", "TEXT"));
        questionTypeBox.getSelectionModel().selectFirst();
        questionTypeBox.getSelectionModel().selectedItemProperty().addListener((obs, old, newVal) -> {
            boolean isMcq = "MCQ".equals(newVal);
            mcqFieldsBox.setVisible(isMcq);
            mcqFieldsBox.setManaged(isMcq);
        });

        questionListView.setItems(questionSummaries);
    }

    @FXML
    public void handleChooseFile() {
        File file = FileHandler.chooseQuestionFile(NavigationManager.getStage());
        if (file != null) {
            selectedQuestionFile = file;
            questionFileLabel.setText(file.getName());
            showStatus("Reference file selected: " + file.getName());
        }
    }

    @FXML
    public void handleChooseQuestionImage() {
        File file = FileHandler.chooseQuestionImage(NavigationManager.getStage());
        if (file != null) {
            pendingQuestionImage = file;
            questionImageLabel.setText(file.getName());
        }
    }

    @FXML
    public void handleAddQuestion() {
        String text = questionTextField.getText().trim();
        if (text.isEmpty()) {
            showStatus("Error: Question text is required.");
            return;
        }

        String typeStr = questionTypeBox.getSelectionModel().getSelectedItem();
        Question.QuestionType type = "TEXT".equals(typeStr)
                ? Question.QuestionType.TEXT : Question.QuestionType.MCQ;

        String a = "", b = "", c = "", d = "";
        char correct = '-';

        if (type == Question.QuestionType.MCQ) {
            a = optionAField.getText().trim();
            b = optionBField.getText().trim();
            c = optionCField.getText().trim();
            d = optionDField.getText().trim();
            String correctStr = correctOptionBox.getSelectionModel().getSelectedItem();

            if (a.isEmpty() || b.isEmpty() || c.isEmpty() || d.isEmpty()) {
                showStatus("Error: All four options are required for MCQ questions.");
                return;
            }
            if (correctStr == null) {
                showStatus("Error: Select the correct answer.");
                return;
            }
            correct = correctStr.charAt(0);
        }

        String imagePath = null;
        if (pendingQuestionImage != null) {
            try {
                imagePath = FileHandler.saveQuestionImage(pendingQuestionImage);
            } catch (IOException e) {
                showStatus("Warning: Could not save question image. Adding without it.");
            }
        }

        int order = pendingQuestions.size() + 1;
        Question q = new Question(0, 0, text, a, b, c, d, correct, order);
        q.setQuestionType(type);
        q.setImagePath(imagePath);
        pendingQuestions.add(q);
        questionSummaries.add(makeSummary(order, q));

        questionTextField.clear();
        optionAField.clear();
        optionBField.clear();
        optionCField.clear();
        optionDField.clear();
        correctOptionBox.getSelectionModel().selectFirst();
        questionTypeBox.getSelectionModel().selectFirst();
        pendingQuestionImage = null;
        questionImageLabel.setText("None");
        questionTextField.requestFocus();

        showStatus(pendingQuestions.size() + " question(s) added.");
    }

    @FXML
    public void handleRemoveQuestion() {
        int index = questionListView.getSelectionModel().getSelectedIndex();
        if (index < 0) {
            showStatus("Select a question from the list to remove it.");
            return;
        }
        pendingQuestions.remove(index);
        questionSummaries.remove(index);
        for (int i = 0; i < pendingQuestions.size(); i++) {
            pendingQuestions.get(i).setQuestionOrder(i + 1);
            questionSummaries.set(i, makeSummary(i + 1, pendingQuestions.get(i)));
        }
        showStatus(pendingQuestions.size() + " question(s) remaining.");
    }

    @FXML
    public void handleSave() {
        String title   = titleField.getText().trim();
        String desc    = descriptionArea.getText().trim();
        String durText = durationField.getText().trim();

        if (title.isEmpty()) {
            showStatus("Error: Exam title is required.");
            return;
        }
        if (title.length() > 200) {
            showStatus("Error: Exam title must be 200 characters or fewer.");
            return;
        }

        int duration;
        try {
            duration = Integer.parseInt(durText);
            if (duration <= 0 || duration > 300) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showStatus("Error: Duration must be between 1 and 300 minutes.");
            return;
        }

        if (pendingQuestions.isEmpty()) {
            showStatus("Error: Add at least one question before saving.");
            return;
        }

        String questionFilePath = null;
        if (selectedQuestionFile != null) {
            try {
                questionFilePath = FileHandler.saveQuestionFile(selectedQuestionFile);
            } catch (IOException e) {
                showStatus("Warning: Could not copy reference file. Saving exam without it.");
            }
        }

        if (SessionManager.getCurrentUser() == null) {
            showStatus("Error: Session expired. Please log in again.");
            return;
        }
        int adminId = SessionManager.getCurrentUser().getId();
        Exam exam   = new Exam(title, desc, questionFilePath, duration, adminId);
        List<Question> snapshot = new ArrayList<>(pendingQuestions);
        final int questionCount  = snapshot.size();

        saveButton.setDisable(true);
        addQuestionButton.setDisable(true);
        showStatus("Saving exam…");

        Task<Integer> task = new Task<>() {
            @Override
            protected Integer call() throws Exception {
                int examId = examDAO.insert(exam);
                if (examId <= 0) throw new Exception("Failed to save exam — please try again.");
                for (Question q : snapshot) {
                    q.setExamId(examId);
                    questionDAO.insert(q);
                }
                return examId;
            }
        };
        task.setOnSucceeded(e -> {
            int examId = task.getValue();
            new Alert(Alert.AlertType.INFORMATION,
                    "Exam \"" + title + "\" saved as DRAFT with " + questionCount + " question(s).\n\n"
                    + "Go to the Admin Dashboard to publish it.",
                    ButtonType.OK).showAndWait();
            showStatus("Exam saved as DRAFT (ID " + examId + "). Publish it from the dashboard.");
            lockForm();
        });
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            showStatus("Error: " + (ex != null ? ex.getMessage() : "Save failed — please try again."));
            saveButton.setDisable(false);
            addQuestionButton.setDisable(false);
        });
        Thread t = new Thread(task, "exam-save");
        t.setDaemon(true);
        t.start();
    }

    @FXML
    public void handleBack() {
        NavigationManager.navigateTo("AdminDashboard.fxml", "Admin Dashboard");
    }

    private String makeSummary(int order, Question q) {
        String typeLabel = q.getQuestionType() == Question.QuestionType.TEXT ? "[TEXT]" : "[MCQ]";
        String imgLabel  = (q.getImagePath() != null && !q.getImagePath().isBlank()) ? " [+img]" : "";
        return "Q" + order + " " + typeLabel + imgLabel + ": " + q.getQuestionText();
    }

    private void lockForm() {
        saveButton.setDisable(true);
        addQuestionButton.setDisable(true);
        removeQuestionButton.setDisable(true);
        titleField.setDisable(true);
        descriptionArea.setDisable(true);
        durationField.setDisable(true);
        questionTextField.setDisable(true);
        optionAField.setDisable(true);
        optionBField.setDisable(true);
        optionCField.setDisable(true);
        optionDField.setDisable(true);
        correctOptionBox.setDisable(true);
        questionTypeBox.setDisable(true);
        chooseQImageButton.setDisable(true);
    }

    private void showStatus(String msg) {
        statusLabel.setText(msg);
    }
}
