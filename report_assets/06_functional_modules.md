# 6. Functional Modules

---

## Module 1: Login

| Item | Value |
|---|---|
| **Purpose** | Authenticate users and route them to the correct dashboard by role |
| **Main Controller** | `LoginController.java` |
| **Main FXML** | `Login.fxml` |
| **Main Service** | `AuthService.java` |
| **Database tables** | `users` |

**Description:**  
The login screen presents a username/password form. On submit, `AuthService.login()` fetches the user from the `users` table, verifies the password (BCrypt or plaintext fallback), upgrades plaintext passwords to BCrypt automatically, stores the user in `SessionManager`, and routes to `AdminDashboard` or `StudentDashboard` based on `Role`.

---

## Module 2: Registration

| Item | Value |
|---|---|
| **Purpose** | Allow new students to create their own accounts |
| **Main Controller** | `RegisterController.java` |
| **Main FXML** | `Register.fxml` |
| **Main Service** | `AuthService.java` |
| **Database tables** | `users` |

**Description:**  
Students self-register using a username and password. `AuthService.registerStudent()` validates the input (length, allowed characters, password strength), checks for duplicate usernames, hashes the password with BCrypt, and inserts the new student row. Admins are seeded directly in the database.

---

## Module 3: Admin Dashboard

| Item | Value |
|---|---|
| **Purpose** | Central hub for admin to manage exams and view submissions |
| **Main Controller** | `AdminDashboardController.java` |
| **Main FXML** | `AdminDashboard.fxml` |
| **Main DAO** | `ExamDAO.java`, `SubmissionDAO.java` |
| **Database tables** | `exams`, `submissions` |

**Description:**  
Displays two `TableView` widgets: all exams (with status) and all submissions (with scores). The admin can create, edit, publish/unpublish, or delete exams. A "Quick Grade" button opens an inline score entry dialog. The "Review & Grade" button opens the full `ExamReview` screen.

---

## Module 4: Student Dashboard

| Item | Value |
|---|---|
| **Purpose** | Show available exams to students and let them launch an exam session |
| **Main Controller** | `StudentDashboardController.java` |
| **Main FXML** | `StudentDashboard.fxml` |
| **Main DAO** | `ExamDAO.java`, `SubmissionDAO.java` |
| **Database tables** | `exams`, `submissions` |

**Description:**  
Displays only `PUBLISHED` exams. Before launching, the controller verifies the student is not already in an exam (`SessionManager.isInExam()`), re-fetches the exam status from the DB to prevent stale data, and confirms the student has not already submitted. On go-ahead, `SessionManager.startExam(exam)` locks the session and navigation moves to `ExamTaking.fxml`.

---

## Module 5: Exam Management (Create & Edit)

| Item | Value |
|---|---|
| **Purpose** | Allow admins to create and edit exams with questions |
| **Main Controller** | `CreateExamController.java`, `EditExamController.java` |
| **Main FXML** | `CreateExam.fxml`, `EditExam.fxml` |
| **Main DAO** | `ExamDAO.java`, `QuestionDAO.java` |
| **Database tables** | `exams`, `questions` |

**Description:**  
A split-panel form: the left side holds exam metadata (title, description, duration, optional reference file); the right side is the inline question builder. Questions can be MCQ (options A–D, correct answer) or TEXT (open-ended). Each question can have an attached image. Questions are listed in a `ListView` and can be removed. On save, the exam row is inserted/updated first, then all questions are synced.

---

## Module 6: Question Management

| Item | Value |
|---|---|
| **Purpose** | Build and store individual exam questions (MCQ and TEXT) |
| **Main Controller** | `CreateExamController.java`, `EditExamController.java` |
| **Main FXML** | `CreateExam.fxml`, `EditExam.fxml` |
| **Main DAO** | `QuestionDAO.java` |
| **Database tables** | `questions` |

**Description:**  
Questions are managed inline within the exam form. Each question has a type selector (MCQ / TEXT), text body, optional image, and — for MCQ — four option fields and a correct-answer selector. The question list is held in memory during editing and batch-saved. Edit mode performs a three-way sync: update existing questions, insert new ones, delete removed ones.

---

## Module 7: Exam Taking

| Item | Value |
|---|---|
| **Purpose** | Present the exam to the student with timer, navigation, and answer recording |
| **Main Controller** | `ExamTakingController.java` |
| **Main FXML** | `ExamTaking.fxml` |
| **Main DAO** | `QuestionDAO.java`, `SubmissionDAO.java` |
| **Database tables** | `questions`, `submissions`, `submission_text_answers` |

**Description:**  
The most complex screen. Loads all questions for the current exam, presents them one at a time with Previous/Next navigation, and shows a live countdown timer. MCQ questions show four `RadioButton` options; TEXT questions show a `TextArea`. The student can also upload a single image as supplementary answer. Answers are held in memory maps (`Map<qId, Character>` for MCQ, `Map<qId, String>` for TEXT) and flushed to the DB on submit. The timer auto-submits at zero.

---

## Module 8: Auto Grading (MCQ)

| Item | Value |
|---|---|
| **Purpose** | Automatically calculate the score for MCQ-only or mixed exams |
| **Main Controller** | `ExamTakingController.java` |
| **Main FXML** | `ExamTaking.fxml` |
| **Main DAO** | `SubmissionDAO.java` |
| **Database tables** | `submissions`, `questions` |

**Description:**  
On submission, `ExamTakingController.doSubmit()` iterates over all questions. For each MCQ question, it compares the student's selected option with `question.getCorrectOption()`. The score is computed as `(correct / total) * 100` (integer). The result is stored directly in `submissions.score`. If the exam has TEXT questions, auto-grading only counts the MCQ portion; TEXT questions are flagged for manual grading.

---

## Module 9: Manual Grading

| Item | Value |
|---|---|
| **Purpose** | Allow admin to review answers and assign or override a score |
| **Main Controller** | `ExamReviewController.java`, `AdminDashboardController.java` |
| **Main FXML** | `ExamReview.fxml`, `AdminDashboard.fxml` |
| **Main DAO** | `SubmissionDAO.java`, `QuestionDAO.java` |
| **Database tables** | `submissions`, `submission_text_answers`, `questions` |

**Description:**  
`ExamReviewController` shows a detailed answer breakdown for each submission. For MCQ questions it marks each answer correct/incorrect. For TEXT questions it displays the student's written answer and notes it requires manual grading. The admin enters a score (0–100) in a text field and saves it. The admin dashboard also provides a quick single-field grade dialog for fast scoring.

---

## Module 10: Results

| Item | Value |
|---|---|
| **Purpose** | Show students their submission history and grades |
| **Main Controller** | `ResultController.java` |
| **Main FXML** | `Result.fxml` |
| **Main DAO** | `SubmissionDAO.java` |
| **Database tables** | `submissions` |

**Description:**  
A two-card layout: KPI counters at the top (Total Submitted, Graded, Pending), and a table below showing exam title, score (or "Pending grading"), and submission timestamp. Data is loaded asynchronously in a background `Task`.

---

## Module 11: AI Study Assistant

| Item | Value |
|---|---|
| **Purpose** | Let students ask study questions during the exam without getting direct answers |
| **Main Controller** | `ExamTakingController.java` |
| **Main FXML** | `ExamTaking.fxml` (AI panel is a separate `Stage`) |
| **Main Service** | `AIServiceFactory.java`, `OpenAIService.java`, `OllamaService.java` |
| **Database tables** | None |

**Description:**  
A "toggle" button in the exam sidebar opens a floating chat window. The system prompt instructs the AI to explain concepts and encourage critical thinking rather than give direct answers. Messages and responses are stored in `List<ChatMessage>` for conversational context. The factory reads `ai.properties` to determine the provider (OpenAI, OpenRouter, or local Ollama). API calls are made on a background thread; a "Thinking…" placeholder is shown while waiting.

---

## Module 12: Webcam Monitoring (Proctoring)

| Item | Value |
|---|---|
| **Purpose** | Deter cheating by showing and recording the student's webcam feed during the exam |
| **Main Controller** | `ExamTakingController.java` |
| **Main FXML** | `ExamTaking.fxml` |
| **Main Service** | `WebcamService.java` |
| **Database tables** | None (frames saved to local disk) |

**Description:**  
`WebcamService` opens the default system webcam at 320×240 and starts a background capture thread at ~10 fps. Each frame is converted from `BufferedImage` (AWT) to JavaFX `Image` via `SwingFXUtils.toFXImage()` and displayed in an `ImageView` in the exam sidebar. When recording is enabled, frames are also saved as JPEG files under `uploads/webcam_recordings/{examTitle}_{timestamp}/`.

---

## Module 13: File Upload

| Item | Value |
|---|---|
| **Purpose** | Allow reference documents and student answer images to be attached to exams and submissions |
| **Main Controller** | `CreateExamController.java`, `EditExamController.java`, `ExamTakingController.java` |
| **Main FXML** | `CreateExam.fxml`, `EditExam.fxml`, `ExamTaking.fxml` |
| **Main Service** | `FileHandler.java` |
| **Database tables** | `exams.question_file_path`, `questions.image_path`, `submissions.answer_image_path` |

**Description:**  
Three types of files can be uploaded: (1) Exam reference documents (PDF, DOCX, images) — stored under `uploads/questions/`; (2) Per-question images (PNG, JPG, GIF, BMP) — stored under `uploads/question_images/`; (3) Student answer images — stored under `uploads/answers/`. All files are validated (≤20 MB, allowed extensions) and renamed to a timestamped sanitized filename before copying.

---

## Module 14: Text (Open-Ended) Questions

| Item | Value |
|---|---|
| **Purpose** | Support free-text answers alongside MCQ in the same exam |
| **Main Controller** | `ExamTakingController.java`, `ExamReviewController.java` |
| **Main FXML** | `ExamTaking.fxml`, `ExamReview.fxml` |
| **Main DAO** | `SubmissionDAO.java`, `QuestionDAO.java` |
| **Database tables** | `questions`, `submission_text_answers` |

**Description:**  
Questions of type `TEXT` hide the MCQ radio buttons and show a `TextArea` instead. Text answers are stored in `Map<Integer, String> textAnswers` during the exam and saved to the `submission_text_answers` table on submit. In the review screen, text answers are loaded per submission and displayed alongside MCQ answers. TEXT questions are skipped during auto-grading and flagged for manual review.
