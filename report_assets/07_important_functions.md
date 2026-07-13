# 7. Important Functions

The table below lists the most significant methods in the project.  
Line numbers are approximate starting lines within each file.

---

| # | Function | Java File | ~Line | Description |
|---|---|---|---|---|
| 1 | `start(Stage primaryStage)` | `MainApp.java` | 15 | JavaFX entry point: creates upload directories, initialises `NavigationManager`, and loads the Login screen. |
| 2 | `login(String username, String password)` | `AuthService.java` | 20 | Looks up user by username, verifies BCrypt (or upgrades plaintext), calls `SessionManager.login()`, returns the authenticated `User`. |
| 3 | `registerStudent(String username, String password)` | `AuthService.java` | 65 | Validates username/password rules, checks duplicates, hashes password, inserts student row, returns the new `User`. |
| 4 | `handleLogin()` | `LoginController.java` | 45 | Runs `AuthService.login()` on a background `Task`; on success routes to admin or student dashboard by role. |
| 5 | `handleSave()` | `CreateExamController.java` | 180 | Validates the exam form, inserts the `Exam` row via `ExamDAO`, then batch-inserts all pending `Question` objects via `QuestionDAO`. |
| 6 | `handleSave()` | `EditExamController.java` | 200 | Updates exam metadata, then performs a three-way sync: updates changed questions, inserts new ones, deletes removed ones — preserving existing question IDs so saved answers remain valid. |
| 7 | `handleStartExam()` | `StudentDashboardController.java` | 100 | Guards against double-entry (re-fetches exam from DB, checks `hasSubmitted`, checks `isInExam`), then locks session with `SessionManager.startExam()` and navigates to `ExamTaking.fxml`. |
| 8 | `initialize()` | `ExamTakingController.java` | 90 | Orchestrates the full exam session startup: role check, load questions, verify no prior submission, start webcam thread, start countdown timer. |
| 9 | `showQuestion(int index)` | `ExamTakingController.java` | 216 | Renders the current question: sets question text, toggles MCQ/TEXT UI mode, loads the question image if present, updates navigation button states. |
| 10 | `doSubmit()` | `ExamTakingController.java` | 340 | Core submission logic: guards against double-submit, auto-calculates MCQ score, saves `Submission` row, saves text answers, stops webcam and AI panel, calls `SessionManager.endExam()`. |
| 11 | `startTimer(int minutes)` | `ExamTakingController.java` | 714 | Creates a JavaFX `Timeline` that fires every second, updates the MM:SS display, shows warning messages at milestone intervals, and calls `autoSubmit()` when time reaches zero. |
| 12 | `sendAiMessage()` | `ExamTakingController.java` | 580 | Takes the student's question, appends a "Thinking…" placeholder to the chat, sends to `AIService.chat()` on a background thread, then replaces the placeholder with the AI's response. |
| 13 | `buildAnswerDisplay(Submission s)` | `ExamReviewController.java` | 200 | Builds the rich answer review text: loads all questions, parses MCQ answers from the pipe-delimited string, loads TEXT answers from the DB, and formats each with student answer vs correct answer. |
| 14 | `handlePublishExam()` | `AdminDashboardController.java` | 145 | Re-reads the exam from the DB (prevents acting on stale cache), toggles `DRAFT ↔ PUBLISHED`, calls `ExamDAO.updateStatus()`. |
| 15 | `chat(String userMessage, List<ChatMessage> history)` | `OpenAIService.java` | 55 | Builds the full JSON payload (system prompt + trimmed history + user message), POSTs to the configured endpoint via `HttpClient`, handles all HTTP error codes, and parses the response content. |
| 16 | `start(Consumer<Image> onFrame)` | `WebcamService.java` | 40 | Opens the system webcam at 320×240, starts a daemon capture thread at ~10 fps, converts each `BufferedImage` to a JavaFX `Image` via `SwingFXUtils`, and pushes it to the UI via the `onFrame` callback. |
| 17 | `copyFile(File source, String targetDir)` | `FileHandler.java` | 90 | Generates a timestamped sanitised filename (`yyyyMMdd_HHmmss_SAFENAME.ext`), validates file size (≤20 MB) and extension, then copies the file to the target directory. |
| 18 | `findTextAnswersBySubmission(int submissionId)` | `SubmissionDAO.java` | 130 | Retrieves all text answers for a submission from `submission_text_answers`; silently returns an empty map if the table does not exist (pre-Phase 3 databases). |
| 19 | `insert(Submission submission)` | `SubmissionDAO.java` | 25 | Inserts the submission row and throws `IllegalStateException` if the unique `(student_id, exam_id)` constraint would be violated (double-submit guard at the DAO level). |
| 20 | `navigateTo(String fxmlFile, String title)` | `NavigationManager.java` | 35 | Loads the FXML, attaches `style.css`, replaces the current scene on the primary `Stage`, and sets the window title — the single screen-switch method used by every controller. |
