# 1. Project Structure

## 1.1 Complete Folder Tree

```
OnlineExaminationSystem1/
├── pom.xml
├── mvnw
├── mvnw.cmd
├── uploads/                              (runtime, created on first launch)
│   ├── questions/                        (reference document files)
│   ├── answers/                          (student answer images)
│   ├── question_images/                  (per-question images)
│   └── webcam_recordings/               (proctoring frames by session)
│       └── ExamTitle_20260629_143022/
│           ├── frame_00001.jpg
│           └── frame_00002.jpg
├── report_assets/                        (this documentation folder)
└── src/
    └── main/
        ├── java/
        │   └── com/exam/
        │       ├── MainApp.java
        │       ├── controller/
        │       │   ├── LoginController.java
        │       │   ├── RegisterController.java
        │       │   ├── AdminDashboardController.java
        │       │   ├── StudentDashboardController.java
        │       │   ├── CreateExamController.java
        │       │   ├── EditExamController.java
        │       │   ├── ExamTakingController.java
        │       │   ├── ExamReviewController.java
        │       │   └── ResultController.java
        │       ├── dao/
        │       │   ├── UserDAO.java
        │       │   ├── ExamDAO.java
        │       │   ├── QuestionDAO.java
        │       │   └── SubmissionDAO.java
        │       ├── model/
        │       │   ├── User.java
        │       │   ├── Exam.java
        │       │   ├── Question.java
        │       │   ├── Submission.java
        │       │   └── Role.java
        │       ├── service/
        │       │   ├── AuthService.java
        │       │   ├── AIService.java           (interface)
        │       │   ├── AIServiceFactory.java
        │       │   ├── OpenAIService.java
        │       │   ├── OllamaService.java
        │       │   └── ChatMessage.java
        │       └── util/
        │           ├── DatabaseConnection.java
        │           ├── FileHandler.java
        │           ├── NavigationManager.java
        │           ├── SessionManager.java
        │           ├── PasswordHasher.java
        │           └── WebcamService.java
        └── resources/
            ├── fxml/
            │   ├── Login.fxml
            │   ├── Register.fxml
            │   ├── AdminDashboard.fxml
            │   ├── StudentDashboard.fxml
            │   ├── CreateExam.fxml
            │   ├── EditExam.fxml
            │   ├── ExamTaking.fxml
            │   ├── ExamReview.fxml
            │   └── Result.fxml
            ├── css/
            │   └── style.css
            ├── database.properties
            ├── ai.properties
            ├── database.sql
            ├── schema.sql
            └── migrate_phase3.sql
```

---

## 1.2 Main Packages

| Package | Path | Purpose |
|---|---|---|
| `com.exam` | `controller/` root | Entry point (`MainApp.java`) |
| `com.exam.controller` | `controller/` | JavaFX controllers — one per screen |
| `com.exam.dao` | `dao/` | Database access objects; all SQL lives here |
| `com.exam.model` | `model/` | Plain domain objects (User, Exam, Question, Submission) |
| `com.exam.service` | `service/` | Cross-cutting logic: authentication, AI chat |
| `com.exam.util` | `util/` | Shared infrastructure: DB connection, sessions, file I/O, webcam |

---

## 1.3 Important Java Classes

| Class | Package | Role |
|---|---|---|
| `MainApp` | `com.exam` | JavaFX `Application` entry point; creates upload dirs |
| `LoginController` | `com.exam.controller` | Login screen; delegates to `AuthService` |
| `RegisterController` | `com.exam.controller` | Student self-registration screen |
| `AdminDashboardController` | `com.exam.controller` | Admin home; exam management + quick grading |
| `StudentDashboardController` | `com.exam.controller` | Student home; exam list + result history |
| `CreateExamController` | `com.exam.controller` | Exam creation with inline question builder |
| `EditExamController` | `com.exam.controller` | Exam editing; syncs question changes to DB |
| `ExamTakingController` | `com.exam.controller` | Full exam session: timer, MCQ/TEXT, webcam, AI |
| `ExamReviewController` | `com.exam.controller` | Admin grading interface with rich answer display |
| `ResultController` | `com.exam.controller` | Student results summary screen |
| `UserDAO` | `com.exam.dao` | CRUD for users table |
| `ExamDAO` | `com.exam.dao` | CRUD for exams table |
| `QuestionDAO` | `com.exam.dao` | CRUD for questions table |
| `SubmissionDAO` | `com.exam.dao` | CRUD for submissions + text answer tables |
| `User` | `com.exam.model` | Domain object: id, username, password, role |
| `Exam` | `com.exam.model` | Domain object: title, description, time limit, status |
| `Question` | `com.exam.model` | Domain object: MCQ or TEXT question with optional image |
| `Submission` | `com.exam.model` | Domain object: student answers, score |
| `Role` | `com.exam.model` | Enum: `ADMIN`, `STUDENT` |
| `AuthService` | `com.exam.service` | Login validation, student registration, BCrypt upgrade |
| `AIServiceFactory` | `com.exam.service` | Singleton factory for OpenAI/OpenRouter/Ollama |
| `OpenAIService` | `com.exam.service` | HTTP client for OpenAI-compatible chat APIs |
| `OllamaService` | `com.exam.service` | Local Ollama wrapper; delegates to `OpenAIService` |
| `ChatMessage` | `com.exam.service` | Immutable record: `role` + `content` |
| `DatabaseConnection` | `com.exam.util` | JDBC connection factory using `database.properties` |
| `FileHandler` | `com.exam.util` | Upload validation, copy, and storage management |
| `NavigationManager` | `com.exam.util` | Single-stage FXML navigation with `pendingExam` handoff |
| `SessionManager` | `com.exam.util` | In-memory login state and active exam lock |
| `PasswordHasher` | `com.exam.util` | BCrypt wrap (12 rounds) via `jbcrypt` |
| `WebcamService` | `com.exam.util` | Webcam capture thread + optional JPEG recording |
