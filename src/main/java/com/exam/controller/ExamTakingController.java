package com.exam.controller;

import com.exam.dao.QuestionDAO;
import com.exam.dao.SubmissionDAO;
import com.exam.model.Exam;
import com.exam.model.Question;
import com.exam.model.Submission;
import com.exam.service.AIService;
import com.exam.service.AIServiceFactory;
import com.exam.service.ChatMessage;
import com.exam.util.FileHandler;
import com.exam.util.NavigationManager;
import com.exam.util.SessionManager;
import com.exam.util.WebcamService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ExamTakingController {

    @FXML private Label       examTitleLabel;
    @FXML private Label       timerLabel;
    @FXML private Label       questionCounterLabel;
    @FXML private Label       questionTextLabel;
    @FXML private RadioButton optionA;
    @FXML private RadioButton optionB;
    @FXML private RadioButton optionC;
    @FXML private RadioButton optionD;
    @FXML private ToggleGroup answersGroup;
    @FXML private Button      prevButton;
    @FXML private Button      nextButton;
    @FXML private Button      submitButton;
    @FXML private Button      viewQuestionFileButton;
    @FXML private Button      uploadImageButton;
    @FXML private Label       imageFileLabel;
    @FXML private Label       statusLabel;
    @FXML private Button      toggleAiButton;

    // Phase 3 — per-question image and open-ended text
    @FXML private HBox      questionImageRow;
    @FXML private ImageView questionImageView;
    @FXML private VBox      mcqOptionsBox;
    @FXML private VBox      textAnswerBox;
    @FXML private TextArea  openAnswerArea;

    // Webcam panel controls (Phase 2)
    @FXML private ImageView webcamView;
    @FXML private Label     webcamStatusLabel;
    @FXML private Button    toggleRecordButton;

    private final QuestionDAO   questionDAO   = new QuestionDAO();
    private final SubmissionDAO submissionDAO = new SubmissionDAO();
    private final WebcamService webcamService = new WebcamService();

    private Exam              currentExam;
    private List<Question>    questions        = new ArrayList<>();
    private int               currentIndex     = 0;
    private final Map<Integer, Character> answers     = new HashMap<>();
    private final Map<Integer, String>   textAnswers  = new HashMap<>();
    private Timeline          timer;
    private int               secondsRemaining;
    private boolean           submitted        = false;
    private boolean           autoSubmitting   = false;
    private File              selectedAnswerImage = null;

    // Phase 4 — AI Assistant
    private AIService                aiService;
    private final List<ChatMessage>  chatHistory     = new ArrayList<>();
    private Stage                    aiStage;
    private TextArea                 chatHistoryArea;
    private TextField                aiInputField;
    private Button                   sendAiButton;
    private static final String      THINKING        = "AI: ⏳ Thinking…";

    @FXML
    public void initialize() {
        if (!SessionManager.isStudent()) {
            NavigationManager.navigateTo("Login.fxml", "Online Examination System — Login");
            return;
        }

        aiService = AIServiceFactory.getInstance();

        currentExam = NavigationManager.getPendingExam();
        if (currentExam == null) {
            showStatus("Error: no exam loaded. Go back and select an exam.");
            disableAll();
            return;
        }

        examTitleLabel.setText(currentExam.getTitle());

        String qfp = currentExam.getQuestionFilePath();
        if (qfp != null && !qfp.isBlank() && new File(qfp).exists()) {
            viewQuestionFileButton.setVisible(true);
            viewQuestionFileButton.setManaged(true);
        } else {
            viewQuestionFileButton.setVisible(false);
            viewQuestionFileButton.setManaged(false);
        }

        if (SessionManager.getCurrentUser() != null) {
            try {
                if (submissionDAO.hasSubmitted(
                        SessionManager.getCurrentUser().getId(), currentExam.getId())) {
                    showStatus("You have already completed this exam.");
                    submitButton.setText("Already Submitted");
                    submitted = true;
                    disableAll();
                    SessionManager.endExam();
                    return;
                }
            } catch (Exception ignored) {}
        }

        disableAll();
        showStatus("Loading exam questions...");
        questionTextLabel.setText("Loading...");
        questionCounterLabel.setText("...");

        Task<List<Question>> loadTask = new Task<>() {
            @Override
            protected List<Question> call() {
                return questionDAO.findByExam(currentExam.getId());
            }
        };
        loadTask.setOnSucceeded(e -> onQuestionsLoaded(loadTask.getValue()));
        loadTask.setOnFailed(e -> {
            questions = new ArrayList<>();
            showStatus("Could not load questions: " + loadTask.getException().getMessage());
            questionTextLabel.setText("Failed to load questions. Contact your administrator.");
            questionCounterLabel.setText("0 / 0");
        });
        Thread t = new Thread(loadTask, "exam-load-questions");
        t.setDaemon(true);
        t.start();
    }

    private void onQuestionsLoaded(List<Question> loaded) {
        questions = loaded;
        if (questions.isEmpty()) {
            questionTextLabel.setText("This exam has no questions yet. Contact your administrator.");
            questionCounterLabel.setText("0 / 0");
            disableAll();
            return;
        }
        startWebcam();
        showQuestion(0);
        startTimer(currentExam.getTimeLimitMinutes());
    }

    // ── Webcam ─────────────────────────────────────────────────────

    private void startWebcam() {
        webcamStatusLabel.setText("Starting camera...");
        Thread t = new Thread(() -> {
            boolean started = webcamService.start(image -> webcamView.setImage(image));
            Platform.runLater(() -> {
                if (started) {
                    webcamStatusLabel.setText("Camera active");
                } else {
                    webcamStatusLabel.setText("No camera detected");
                    toggleRecordButton.setDisable(true);
                }
            });
        }, "webcam-init");
        t.setDaemon(true);
        t.start();
    }

    @FXML
    public void handleToggleRecording() {
        if (!webcamService.isRunning()) return;
        if (webcamService.isRecording()) {
            webcamService.stopRecording();
            toggleRecordButton.setText("Start Recording");
            toggleRecordButton.setStyle("");
            webcamStatusLabel.setText("Camera active");
        } else {
            webcamService.startRecording(currentExam.getTitle());
            if (webcamService.isRecording()) {
                toggleRecordButton.setText("■ Stop Recording");
                toggleRecordButton.setStyle("-fx-background-color: #e74c3c;");
                webcamStatusLabel.setText("Recording...");
            } else {
                webcamStatusLabel.setText("Recording failed — check disk space.");
            }
        }
    }

    // ── Question display ───────────────────────────────────────────

    private void showQuestion(int index) {
        currentIndex = index;
        Question q   = questions.get(index);
        boolean isMcq = q.getQuestionType() == Question.QuestionType.MCQ;

        questionCounterLabel.setText("Question " + (index + 1) + " / " + questions.size());
        questionTextLabel.setText(q.getQuestionText());

        // Per-question image
        String imgPath = q.getImagePath();
        if (imgPath != null && !imgPath.isBlank() && new File(imgPath).exists()) {
            try {
                questionImageView.setImage(new Image(new File(imgPath).toURI().toString()));
                questionImageRow.setVisible(true);
                questionImageRow.setManaged(true);
            } catch (Exception ignored) {
                questionImageRow.setVisible(false);
                questionImageRow.setManaged(false);
            }
        } else {
            questionImageView.setImage(null);
            questionImageRow.setVisible(false);
            questionImageRow.setManaged(false);
        }

        mcqOptionsBox.setVisible(isMcq);
        mcqOptionsBox.setManaged(isMcq);
        textAnswerBox.setVisible(!isMcq);
        textAnswerBox.setManaged(!isMcq);

        if (isMcq) {
            optionA.setText("A)  " + q.getOptionA());
            optionB.setText("B)  " + q.getOptionB());
            optionC.setText("C)  " + q.getOptionC());
            optionD.setText("D)  " + q.getOptionD());

            optionA.setDisable(false);
            optionB.setDisable(false);
            optionC.setDisable(false);
            optionD.setDisable(false);

            answersGroup.selectToggle(null);
            Character saved = answers.get(q.getId());
            if (saved != null) {
                switch (saved) {
                    case 'A' -> optionA.setSelected(true);
                    case 'B' -> optionB.setSelected(true);
                    case 'C' -> optionC.setSelected(true);
                    case 'D' -> optionD.setSelected(true);
                }
            }
        } else {
            openAnswerArea.setDisable(false);
            String savedText = textAnswers.get(q.getId());
            openAnswerArea.setText(savedText != null ? savedText : "");
        }

        submitButton.setDisable(false);
        uploadImageButton.setDisable(false);
        prevButton.setDisable(index == 0);
        nextButton.setDisable(index == questions.size() - 1);

        int mcqAnswered  = answers.size();
        int textAnswered = (int) textAnswers.values().stream().filter(s -> !s.isBlank()).count();
        showStatus("Answered: " + (mcqAnswered + textAnswered) + " / " + questions.size());
    }

    private void saveCurrentAnswer() {
        if (questions.isEmpty()) return;
        Question q         = questions.get(currentIndex);
        int      questionId = q.getId();

        if (q.getQuestionType() == Question.QuestionType.MCQ) {
            Toggle selected = answersGroup.getSelectedToggle();
            if (selected == null)          answers.remove(questionId);
            else if (selected == optionA)  answers.put(questionId, 'A');
            else if (selected == optionB)  answers.put(questionId, 'B');
            else if (selected == optionC)  answers.put(questionId, 'C');
            else if (selected == optionD)  answers.put(questionId, 'D');
        } else {
            String text = openAnswerArea.getText().trim();
            if (!text.isEmpty()) textAnswers.put(questionId, text);
            else                 textAnswers.remove(questionId);
        }
    }

    // ── Navigation ─────────────────────────────────────────────────

    @FXML public void handlePrevious() {
        saveCurrentAnswer();
        if (currentIndex > 0) showQuestion(currentIndex - 1);
    }

    @FXML public void handleNext() {
        saveCurrentAnswer();
        if (currentIndex < questions.size() - 1) showQuestion(currentIndex + 1);
    }

    // ── Submission ─────────────────────────────────────────────────

    @FXML
    public void handleSubmit() {
        if (submitted) return;
        saveCurrentAnswer();

        long mcqAnswered  = answers.size();
        long textAnswered = textAnswers.values().stream().filter(s -> !s.isBlank()).count();
        long answered     = mcqAnswered + textAnswered;
        long total        = questions.size();

        String msg = (answered < total)
                ? "You have answered " + answered + " of " + total + " questions.\nSubmit anyway?"
                : "Submit your exam? You cannot change answers after submitting.";

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, msg, ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Submission");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                if (timer != null) timer.stop();
                disableAll();
                doSubmit();
            }
        });
    }

    private void autoSubmit() {
        if (autoSubmitting) return;
        autoSubmitting = true;
        Platform.runLater(() -> {
            showStatus("Time's up! Submitting automatically...");
            disableAll();
            doSubmit();
        });
    }

    private void doSubmit() {
        if (submitted) return;
        if (SessionManager.getCurrentUser() == null || currentExam == null) {
            showStatus("Session expired. Please log in again.");
            if (timer != null) timer.stop();
            return;
        }

        submitted = true;
        int studentId = SessionManager.getCurrentUser().getId();
        int examId    = currentExam.getId();

        try {
            if (submissionDAO.hasSubmitted(studentId, examId)) {
                showStatus("You have already submitted this exam.");
                webcamService.stop();
                return;
            }

            StringBuilder sb = new StringBuilder();
            for (Map.Entry<Integer, Character> e : answers.entrySet()) {
                if (sb.length() > 0) sb.append("|");
                sb.append(e.getKey()).append(":").append(e.getValue());
            }

            long mcqTotal = questions.stream()
                    .filter(q -> q.getQuestionType() == Question.QuestionType.MCQ).count();
            int correct = 0;
            for (Question q : questions) {
                if (q.getQuestionType() == Question.QuestionType.MCQ) {
                    Character sel = answers.get(q.getId());
                    if (sel != null && sel == q.getCorrectOption()) correct++;
                }
            }
            int score = (mcqTotal == 0) ? 0 : (int)(correct * 100L / mcqTotal);

            String answerImagePath = null;
            if (selectedAnswerImage != null) {
                try {
                    answerImagePath = FileHandler.saveAnswerFile(selectedAnswerImage);
                } catch (IOException ex) {
                    showStatus("Warning: could not save image. Submitting without it.");
                }
            }

            Submission sub = new Submission(studentId, examId, sb.toString(), answerImagePath);
            int subId = submissionDAO.insert(sub);

            if (subId > 0) {
                submissionDAO.updateScore(subId, score);
                if (!textAnswers.isEmpty()) {
                    submissionDAO.insertTextAnswers(subId, textAnswers);
                }
                SessionManager.endExam();
                webcamService.stop();
                closeAiPanel();
                submitButton.setText("Submitted");

                if (mcqTotal == questions.size()) {
                    showStatus("Submitted! Score: " + correct + " / " + mcqTotal
                            + "  (" + score + "%)");
                } else if (mcqTotal == 0) {
                    showStatus("Submitted! Open-ended answers saved. Your teacher will grade your submission.");
                } else {
                    showStatus("Submitted! MCQ: " + correct + "/" + mcqTotal + " (" + score + "%)."
                            + " Open-ended answers pending teacher grading.");
                }
            } else {
                submitted = false;
                enableInputs();
                showStatus("Submission failed — please try again.");
            }
        } catch (Exception e) {
            submitted = false;
            enableInputs();
            showStatus("Submission error: " + e.getMessage() + " — Please try again.");
        }
    }

    // ── Per-question image popup ───────────────────────────────────

    @FXML
    public void handleViewQuestionImage() {
        if (questions.isEmpty()) return;
        String imgPath = questions.get(currentIndex).getImagePath();
        if (imgPath == null || imgPath.isBlank()) return;
        File f = new File(imgPath);
        if (f.exists()) showImagePopup(f);
        else showStatus("Question image file not found.");
    }

    // ── Answer image upload ────────────────────────────────────────

    @FXML
    public void handleUploadImage() {
        if (submitted) return;
        File file = FileHandler.chooseAnswerImage(NavigationManager.getStage());
        if (file != null) {
            selectedAnswerImage = file;
            imageFileLabel.setText(file.getName());
            showStatus("Image selected: " + file.getName());
        }
    }

    // ── Question file viewer ───────────────────────────────────────

    @FXML
    public void handleViewQuestionFile() {
        if (currentExam == null) return;
        String path = currentExam.getQuestionFilePath();
        if (path == null || path.isBlank()) return;

        File file = new File(path);
        if (!file.exists()) {
            showStatus("Question file not found: " + file.getName());
            return;
        }

        String lower = path.toLowerCase();
        if (lower.endsWith(".png") || lower.endsWith(".jpg")
                || lower.endsWith(".jpeg") || lower.endsWith(".gif")
                || lower.endsWith(".bmp")) {
            showImagePopup(file);
        } else {
            openWithDesktop(file);
        }
    }

    private void showImagePopup(File file) {
        try {
            Image image = new Image(file.toURI().toString());
            ImageView iv = new ImageView(image);
            iv.setPreserveRatio(true);
            iv.setFitWidth(700);
            iv.setFitHeight(500);

            Stage popup = new Stage();
            popup.initOwner(NavigationManager.getStage());
            popup.initModality(javafx.stage.Modality.WINDOW_MODAL);
            popup.setTitle(file.getName());
            popup.setScene(new Scene(new StackPane(iv)));
            popup.show();
        } catch (Exception e) {
            showStatus("Could not display image: " + e.getMessage());
        }
    }

    private void openWithDesktop(File file) {
        if (!Desktop.isDesktopSupported()) {
            showStatus("Cannot open file: Desktop API not supported on this system.");
            return;
        }
        Desktop desktop = Desktop.getDesktop();
        if (!desktop.isSupported(Desktop.Action.OPEN)) {
            showStatus("Cannot open file: OPEN action not supported on this system.");
            return;
        }
        try {
            desktop.open(file);
        } catch (IOException e) {
            showStatus("Could not open file: " + e.getMessage());
        }
    }

    // ── AI Assistant ───────────────────────────────────────────────

    @FXML
    public void handleToggleAiPanel() {
        if (aiStage == null) {
            aiStage = buildAiStage();
        }
        if (aiStage.isShowing()) {
            aiStage.hide();
            toggleAiButton.setText("AI Assistant ▼");
        } else {
            aiStage.show();
            toggleAiButton.setText("AI Assistant ▲");
            if (aiInputField != null) aiInputField.requestFocus();
        }
    }

    private Stage buildAiStage() {
        // Header
        Label header = new Label("AI Study Assistant");
        header.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        // Chat history (read-only)
        chatHistoryArea = new TextArea();
        chatHistoryArea.setEditable(false);
        chatHistoryArea.setWrapText(true);
        chatHistoryArea.getStyleClass().add("text-area");
        VBox.setVgrow(chatHistoryArea, Priority.ALWAYS);

        if (aiService.isConfigured()) {
            chatHistoryArea.setText(
                "AI Study Assistant ready!\n\n"
                + "Ask any study question — I'll help you understand\n"
                + "concepts without giving direct exam answers.");
        } else {
            chatHistoryArea.setText(
                "⚠ AI Assistant is not configured.\n\n"
                + "── Diagnostic ─────────────────────────\n"
                + AIServiceFactory.diagnose()
                + "\n────────────────────────────────────────\n\n"
                + "After updating ai.properties, restart the application.");
        }

        // User input field
        aiInputField = new TextField();
        aiInputField.setPromptText("Ask a study question...");
        aiInputField.getStyleClass().add("text-field");
        aiInputField.setOnAction(e -> sendAiMessage());
        HBox.setHgrow(aiInputField, Priority.ALWAYS);

        // Buttons
        sendAiButton = new Button("Send");
        sendAiButton.getStyleClass().add("primary-button");
        sendAiButton.setOnAction(e -> sendAiMessage());

        Button clearBtn = new Button("Clear");
        clearBtn.getStyleClass().add("secondary-button");
        clearBtn.setOnAction(e -> clearChat());

        HBox inputRow = new HBox(6, aiInputField, sendAiButton, clearBtn);
        inputRow.setAlignment(Pos.CENTER_LEFT);

        VBox root = new VBox(8, header, chatHistoryArea, inputRow);
        root.setPadding(new Insets(12));

        Scene scene = new Scene(root, 400, 440);

        // Apply app stylesheet so buttons use the same style
        try {
            URL cssUrl = getClass().getResource("/css/style.css");
            if (cssUrl != null) scene.getStylesheets().add(cssUrl.toExternalForm());
        } catch (Exception ignored) {}

        Stage stage = new Stage();
        stage.setTitle("AI Study Assistant");
        stage.initOwner(NavigationManager.getStage());
        // Non-modal: exam timer and webcam continue unaffected
        stage.setScene(scene);
        stage.setMinWidth(320);
        stage.setMinHeight(300);

        // Position to the right of the exam window
        Stage owner = NavigationManager.getStage();
        stage.setX(owner.getX() + owner.getWidth() - 20);
        stage.setY(owner.getY() + 40);

        stage.setOnHidden(e -> {
            if (toggleAiButton != null) toggleAiButton.setText("AI Assistant ▼");
        });

        return stage;
    }

    private void sendAiMessage() {
        if (aiInputField == null || chatHistoryArea == null) return;
        String message = aiInputField.getText().trim();
        if (message.isEmpty()) return;

        aiInputField.clear();
        appendToChat("You: " + message);

        if (!aiService.isConfigured()) {
            appendToChat("AI: ⚠ Not configured.\n\n"
                    + AIServiceFactory.diagnose());
            return;
        }

        setAiInputsEnabled(false);
        appendToChat(THINKING);

        List<ChatMessage> historySnapshot = new ArrayList<>(chatHistory);
        chatHistory.add(new ChatMessage("user", message));

        Task<String> task = new Task<>() {
            @Override
            protected String call() throws Exception {
                return aiService.chat(message, historySnapshot);
            }
        };
        task.setOnSucceeded(e -> {
            String reply = task.getValue();
            chatHistory.add(new ChatMessage("assistant", reply));
            replaceInChat(THINKING, "AI: " + reply);
            setAiInputsEnabled(true);
        });
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            String err = ex != null ? ex.getMessage() : "Unknown error";
            replaceInChat(THINKING, "AI: ⚠ " + err);
            setAiInputsEnabled(true);
        });

        Thread t = new Thread(task, "ai-chat");
        t.setDaemon(true);
        t.start();
    }

    private void setAiInputsEnabled(boolean enabled) {
        if (sendAiButton != null) sendAiButton.setDisable(!enabled);
        if (aiInputField != null) {
            aiInputField.setDisable(!enabled);
            if (enabled) aiInputField.requestFocus();
        }
    }

    private void replaceInChat(String placeholder, String replacement) {
        if (chatHistoryArea == null) return;
        String current = chatHistoryArea.getText();
        int idx = current.lastIndexOf(placeholder);
        if (idx >= 0) {
            chatHistoryArea.setText(current.substring(0, idx) + replacement);
        } else {
            appendToChat(replacement);
        }
        chatHistoryArea.setScrollTop(Double.MAX_VALUE);
    }

    private void clearChat() {
        chatHistory.clear();
        if (chatHistoryArea != null) chatHistoryArea.clear();
    }

    private void appendToChat(String line) {
        if (chatHistoryArea == null) return;
        String current = chatHistoryArea.getText();
        chatHistoryArea.setText(current.isBlank() ? line : current + "\n\n" + line);
        chatHistoryArea.setScrollTop(Double.MAX_VALUE);
    }

    private void closeAiPanel() {
        if (aiStage != null && aiStage.isShowing()) aiStage.hide();
    }

    // ── Back ───────────────────────────────────────────────────────

    @FXML
    public void handleBack() {
        if (submitted || currentExam == null || questions.isEmpty()) {
            exitToDashboard();
            return;
        }
        new Alert(Alert.AlertType.WARNING,
                "You cannot leave an active exam.\n\n"
                + "Submit your exam to return to the dashboard.\n"
                + "Your answers are saved as you navigate between questions.",
                ButtonType.OK)
            .showAndWait();
    }

    private void exitToDashboard() {
        if (timer != null) timer.stop();
        webcamService.stop();
        closeAiPanel();
        SessionManager.endExam();
        NavigationManager.navigateTo("StudentDashboard.fxml", "Student Dashboard");
    }

    // ── Timer ──────────────────────────────────────────────────────

    private void startTimer(int minutes) {
        if (timer != null) timer.stop();
        secondsRemaining = minutes * 60;
        updateTimerLabel();

        timer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (submitted) return;
            secondsRemaining--;
            if (secondsRemaining <= 0) {
                secondsRemaining = 0;
                updateTimerLabel();
                timer.stop();
                autoSubmit();
            } else {
                updateTimerLabel();
                if (secondsRemaining <= 60) {
                    timerLabel.setStyle(
                        "-fx-text-fill: #e74c3c; -fx-font-size: 20px; -fx-font-weight: bold;");
                }
                switch (secondsRemaining) {
                    case 300 -> showStatus("5 minutes remaining.");
                    case 60  -> showStatus("1 minute remaining!");
                    case 30  -> showStatus("30 seconds remaining!");
                    case 10  -> showStatus("10 seconds remaining — exam will auto-submit!");
                }
            }
        }));
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void updateTimerLabel() {
        int m = secondsRemaining / 60;
        int s = secondsRemaining % 60;
        timerLabel.setText(String.format("%02d:%02d", m, s));
    }

    // ── Helpers ────────────────────────────────────────────────────

    private void disableAll() {
        optionA.setDisable(true);
        optionB.setDisable(true);
        optionC.setDisable(true);
        optionD.setDisable(true);
        openAnswerArea.setDisable(true);
        prevButton.setDisable(true);
        nextButton.setDisable(true);
        submitButton.setDisable(true);
        uploadImageButton.setDisable(true);
    }

    private void enableInputs() {
        optionA.setDisable(false);
        optionB.setDisable(false);
        optionC.setDisable(false);
        optionD.setDisable(false);
        openAnswerArea.setDisable(false);
        submitButton.setDisable(false);
        uploadImageButton.setDisable(false);
        if (!questions.isEmpty()) {
            prevButton.setDisable(currentIndex == 0);
            nextButton.setDisable(currentIndex == questions.size() - 1);
            showQuestion(currentIndex);
        }
        if (secondsRemaining > 0 && timer != null) {
            timer.play();
        }
    }

    private void showStatus(String msg) {
        statusLabel.setText(msg);
    }
}
