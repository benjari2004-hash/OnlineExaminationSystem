# 3. System Architecture

## 3.1 Overview

The application follows a layered **MVC + DAO** architecture. There is no web server; everything runs as a single desktop process with a direct JDBC connection to MySQL.

```
┌─────────────────────────────────────────────────────────────────┐
│                        Presentation Layer                        │
│  ┌──────────────┐   ┌──────────────────────────────────────┐   │
│  │  FXML Files  │ → │         Controllers (9 classes)       │   │
│  │  (9 screens) │   │  Handle UI events, input validation,  │   │
│  │  + style.css │   │  background Tasks, navigation         │   │
│  └──────────────┘   └─────────────────┬────────────────────┘   │
└────────────────────────────────────────┼────────────────────────┘
                                         │ calls
┌────────────────────────────────────────▼────────────────────────┐
│                         Service Layer                            │
│  ┌─────────────────┐   ┌──────────────────────────────────────┐ │
│  │   AuthService   │   │   AIServiceFactory / AIService       │ │
│  │  (login, reg.)  │   │  (OpenAI / OpenRouter / Ollama)      │ │
│  └────────┬────────┘   └──────────────────────────────────────┘ │
└───────────┼─────────────────────────────────────────────────────┘
            │ calls
┌───────────▼─────────────────────────────────────────────────────┐
│                          DAO Layer                               │
│  UserDAO   ExamDAO   QuestionDAO   SubmissionDAO                 │
│  (all SQL PreparedStatements + ResultSet mapping live here)      │
└───────────┬─────────────────────────────────────────────────────┘
            │ JDBC
┌───────────▼─────────────────────────────────────────────────────┐
│                       MySQL Database                             │
│  online_exam_db: users, exams, questions,                        │
│                  submissions, submission_text_answers            │
└─────────────────────────────────────────────────────────────────┘

Cross-cutting utilities (used by all layers):
  SessionManager    – in-memory login state and active exam lock
  NavigationManager – single-Stage FXML swapping + pendingExam handoff
  DatabaseConnection – JDBC factory (reads database.properties)
  FileHandler       – upload validation, copy, and path management
  PasswordHasher    – BCrypt 12-rounds via jbcrypt
  WebcamService     – background capture thread + JPEG recording
```

---

## 3.2 UI Layer (FXML)

Each screen is an FXML file paired with exactly one controller class. JavaFX loads the FXML and injects `@FXML`-annotated fields into the controller via reflection.

- All FXML files are in `src/main/resources/fxml/`
- A single CSS file (`src/main/resources/css/style.css`) is applied to every scene by `NavigationManager.navigateTo()`
- Layouts are built with standard JavaFX containers: `BorderPane`, `VBox`, `HBox`, `SplitPane`, `ScrollPane`
- There is **no JavaFX MVVM or data binding framework** — controllers manipulate nodes directly

---

## 3.3 Controller Layer

Controllers handle all user interaction. Responsibilities:

- **Field validation** — performed inline before calling services/DAOs
- **Background execution** — long-running DB calls are wrapped in `javafx.concurrent.Task` to avoid freezing the UI thread; results are applied with `Platform.runLater()`
- **Navigation** — all screen transitions go through `NavigationManager.navigateTo(fxmlFile, title)`
- **Role guard** — each controller's `initialize()` checks `SessionManager` and redirects if the wrong role is present

Key controllers by function:

| Controller | Responsibility |
|---|---|
| `LoginController` | Authenticates via `AuthService`, routes by role |
| `RegisterController` | Self-registration for students |
| `AdminDashboardController` | Exam lifecycle management + quick grading |
| `StudentDashboardController` | Shows published exams + launches exam session |
| `CreateExamController` | Multi-step form: exam metadata + inline question builder |
| `EditExamController` | Same as Create but pre-populated; syncs question edits to DB |
| `ExamTakingController` | Full exam session: timer, MCQ/TEXT answers, webcam, AI chat |
| `ExamReviewController` | Admin grading: rich answer display, score entry |
| `ResultController` | Student's own submission history with KPI summary |

---

## 3.4 DAO Layer

All SQL is inside DAO classes. No SQL appears in controllers or services.

- Each DAO maps to one or two database tables
- `PreparedStatement` is used for all queries (prevents SQL injection)
- Each DAO has a private `mapRow(ResultSet rs)` method that converts a row into a model object
- DAOs obtain and close their own connections per method call (no connection pooling)

| DAO | Tables accessed |
|---|---|
| `UserDAO` | `users` |
| `ExamDAO` | `exams` |
| `QuestionDAO` | `questions` |
| `SubmissionDAO` | `submissions`, `submission_text_answers` |

---

## 3.5 Model Layer

Plain Java objects with no annotations or framework dependency. They carry data between layers.

| Model | Key Fields |
|---|---|
| `User` | `id`, `username`, `password`, `Role role`, `LocalDateTime createdAt` |
| `Exam` | `id`, `title`, `description`, `questionFilePath`, `timeLimitMinutes`, `Status status`, `createdBy` |
| `Question` | `id`, `examId`, `questionText`, options A–D, `correctOption`, `questionOrder`, `QuestionType`, `imagePath` |
| `Submission` | `id`, `studentId`, `examId`, `answerText`, `answerFilePath`, `submittedAt`, `Integer score` |
| `Role` | Enum: `ADMIN`, `STUDENT` |

---

## 3.6 Database Layer

- **DBMS:** MySQL, single database `online_exam_db`
- **Connection config:** `src/main/resources/database.properties`
- **Connection class:** `DatabaseConnection.java` — static factory, reads properties, constructs JDBC URL
- **Schema init:** `src/main/resources/database.sql` — creates all 5 tables + seeds data
- **No ORM** is used; all queries are raw JDBC

---

## 3.7 Utility Module

| Utility | Responsibility |
|---|---|
| `DatabaseConnection` | Returns `java.sql.Connection`; handles driver loading and diagnostics |
| `SessionManager` | Static singleton; stores logged-in `User` and `activeExam`; prevents exam-hopping |
| `NavigationManager` | Static singleton; holds the primary `Stage`; swaps scenes by loading FXML |
| `FileHandler` | Validates size (≤20 MB), extension, copies to timestamped filename under `uploads/` |
| `PasswordHasher` | `hash()` and `verify()` wrappers around `jbcrypt`; `isHashed()` detects legacy plaintext |
| `WebcamService` | Opens default webcam at 320×240; runs a daemon capture thread; optionally saves JPEG frames |

---

## 3.8 AI Module

The AI module is a pluggable service resolved at startup:

```
ai.properties
    └─► AIServiceFactory.getInstance()
            ├─► OpenAIService   (provider=openai)
            ├─► OpenAIService*  (provider=openrouter, with extra headers)
            └─► OllamaService   (provider=ollama → wraps OpenAIService at local URL)
```

- `AIService` is an interface with two methods: `isConfigured()` and `chat(message, history)`
- `OpenAIService` manually constructs JSON, uses `java.net.http.HttpClient` (HTTP/1.1), parses the response with custom string parsing — no external JSON library
- `ChatMessage` is a Java `record` (`role`, `content`) used to maintain chat history
- The AI panel is a separate `Stage` (floating window) opened from `ExamTakingController`

---

## 3.9 Application Startup Sequence

```
main(args)
  └─► MainApp.start(primaryStage)
        ├─► FileHandler.initDirectories()     // create uploads/ subdirs
        ├─► NavigationManager.init(stage)     // register primary stage, min size 800×600
        └─► NavigationManager.navigateTo("Login.fxml", "Online Exam System")
```

From there, all navigation is event-driven: button clicks → `handleXxx()` → `NavigationManager.navigateTo()`.
