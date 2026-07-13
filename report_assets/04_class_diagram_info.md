# 4. Class Diagram Information

> This file provides structured data for drawing a UML Class Diagram.  
> No images are generated here — use this data in draw.io, PlantUML, or Lucidchart.

---

## 4.1 Model Classes

### `Role` (Enum)
- **Responsibility:** Defines the two user roles in the system.
- **Values:** `ADMIN`, `STUDENT`
- **Used by:** `User`, `SessionManager`, all controllers

---

### `User`
- **Responsibility:** Represents a registered user (admin or student).
- **Fields:** `int id`, `String username`, `String password`, `Role role`, `LocalDateTime createdAt`
- **Key Methods:**
  - `User(String username, String password, Role role)` — creation constructor
  - Getters and setters for all fields
  - `equals(Object)` — by `id`
- **Relationships:**
  - Uses `Role` (enum field)
  - Persisted by `UserDAO`
  - Held by `SessionManager` at runtime

---

### `Exam`
- **Responsibility:** Represents an exam created by an admin.
- **Nested Enum:** `Status { DRAFT, PUBLISHED }`
- **Fields:** `int id`, `String title`, `String description`, `String questionFilePath`, `int timeLimitMinutes`, `Status status`, `int createdBy`, `LocalDateTime createdAt`
- **Key Methods:**
  - `Exam(String title, String description, String questionFilePath, int timeLimitMinutes, int createdBy)` — creation constructor (defaults: `status=DRAFT`)
  - Getters and setters for all fields
  - `equals(Object)` — by `id`
- **Relationships:**
  - Persisted by `ExamDAO`
  - Has many `Question` objects (1:N via `exam_id`)
  - Has many `Submission` objects (1:N via `exam_id`)
  - Passed between screens via `NavigationManager.pendingExam`

---

### `Question`
- **Responsibility:** Represents a single question (MCQ or open-text) within an exam.
- **Nested Enum:** `QuestionType { MCQ, TEXT }`
- **Fields:** `int id`, `int examId`, `String questionText`, `String optionA`, `String optionB`, `String optionC`, `String optionD`, `char correctOption`, `int questionOrder`, `QuestionType questionType`, `String imagePath`
- **Key Methods:**
  - `String getOptionByLetter(char letter)` — returns option text for A/B/C/D
  - Getters and setters for all fields
  - `equals(Object)` — by `id`
- **Relationships:**
  - Belongs to `Exam` (many-to-one via `examId`)
  - Persisted by `QuestionDAO`

---

### `Submission`
- **Responsibility:** Represents a student's completed exam attempt with answers and grade.
- **Fields:** `int id`, `int studentId`, `int examId`, `String answerText`, `String answerFilePath`, `LocalDateTime submittedAt`, `Integer score`, `String studentUsername` (JOIN), `String examTitle` (JOIN)
- **Key Methods:**
  - `Submission(int studentId, int examId, String answerText, String answerFilePath)` — creation constructor
  - `boolean isGraded()` — returns `score != null`
  - Getters and setters for all fields
- **Relationships:**
  - Belongs to `User` (student) via `studentId`
  - Belongs to `Exam` via `examId`
  - Persisted by `SubmissionDAO`

---

## 4.2 DAO Classes

### `UserDAO`
- **Responsibility:** All database operations for the `users` table.
- **Main Methods:**
  - `Optional<User> findByUsername(String username)`
  - `Optional<User> findById(int id)`
  - `List<User> findAllStudents()`
  - `int insert(User user)` — returns generated `user_id`
  - `void updatePassword(int userId, String hashedPassword)`
  - `boolean usernameExists(String username)`
- **Relationships:** Creates/returns `User` objects; uses `DatabaseConnection`

---

### `ExamDAO`
- **Responsibility:** All database operations for the `exams` table.
- **Main Methods:**
  - `int insert(Exam exam)` — returns generated `id`
  - `void update(Exam exam)`
  - `void delete(int id)` — cascades to `questions` and `submissions`
  - `Optional<Exam> findById(int id)`
  - `List<Exam> findAll()` — all exams (admin view)
  - `List<Exam> findPublished()` — PUBLISHED only (student view)
  - `void updateStatus(int examId, Exam.Status status)`
- **Relationships:** Creates/returns `Exam` objects; uses `DatabaseConnection`

---

### `QuestionDAO`
- **Responsibility:** All database operations for the `questions` table.
- **Main Methods:**
  - `int insert(Question q)` — returns generated `id`
  - `void update(Question q)`
  - `List<Question> findByExam(int examId)` — ordered by `question_order ASC`
  - `void deleteByExam(int examId)` — batch delete
  - `void deleteById(int id)` — selective delete
  - `int countByExam(int examId)`
- **Relationships:** Creates/returns `Question` objects; uses `DatabaseConnection`

---

### `SubmissionDAO`
- **Responsibility:** All database operations for `submissions` and `submission_text_answers` tables.
- **Main Methods:**
  - `int insert(Submission submission)` — returns generated `submission_id`; enforces no double-submit
  - `void updateScore(int submissionId, int score)`
  - `Optional<Submission> findByStudentAndExam(int studentId, int examId)`
  - `List<Submission> findByStudent(int studentId)`
  - `List<Submission> findByExam(int examId)`
  - `List<Submission> findAll()`
  - `boolean hasSubmitted(int studentId, int examId)`
  - `void insertTextAnswers(int submissionId, Map<Integer, String> textAnswers)`
  - `Map<Integer, String> findTextAnswersBySubmission(int submissionId)`
- **Relationships:** Creates/returns `Submission` objects; uses `DatabaseConnection`

---

## 4.3 Service Classes

### `AuthService`
- **Responsibility:** Login validation, student registration, BCrypt password upgrade.
- **Main Methods:**
  - `User login(String username, String password)` — validates, upgrades passwords, calls `SessionManager.login()`
  - `void logout()`
  - `User registerStudent(String username, String password)` — validates, hashes, inserts
- **Relationships:**
  - Uses `UserDAO`, `PasswordHasher`, `SessionManager`
  - Returns `User`

---

### `AIService` (Interface)
- **Responsibility:** Defines the contract for all AI provider implementations.
- **Methods:**
  - `boolean isConfigured()`
  - `String chat(String userMessage, List<ChatMessage> history) throws Exception`
- **Implementations:** `OpenAIService`, `OllamaService`

---

### `AIServiceFactory`
- **Responsibility:** Reads `ai.properties` and creates the correct `AIService` implementation; singleton.
- **Main Methods:**
  - `static AIService getInstance()` — double-checked lazy singleton
  - `static AIService create()` — reads config, dispatches
  - `static String diagnose()` — returns human-readable config status
- **Relationships:** Creates `OpenAIService` or `OllamaService`; reads `ai.properties`

---

### `OpenAIService`
- **Responsibility:** HTTP client implementation for OpenAI-compatible APIs (OpenAI and OpenRouter).
- **Fields:** `String apiKey`, `String model`, `String baseUrl`, `Map<String, String> extraHeaders`, `HttpClient client`
- **Main Methods:**
  - `boolean isConfigured()` — `true` if `apiKey` non-empty
  - `String chat(String userMessage, List<ChatMessage> history) throws Exception`
  - `String extractContent(String json)` — manual JSON parsing
  - `String escape(String s)` — JSON string escaping
- **Relationships:** Implements `AIService`; uses `ChatMessage`

---

### `OllamaService`
- **Responsibility:** Adapts the local Ollama server's OpenAI-compatible endpoint.
- **Main Methods:**
  - `boolean isConfigured()` — always `true`
  - `String chat(String userMessage, List<ChatMessage> history) throws Exception` — delegates to inner `OpenAIService`, wraps connection errors
- **Relationships:** Implements `AIService`; wraps `OpenAIService`

---

### `ChatMessage` (Record)
- **Responsibility:** Immutable message in the AI chat history.
- **Fields:** `String role`, `String content`
- **Used by:** `AIService.chat()`, `ExamTakingController`

---

## 4.4 Utility Classes

### `DatabaseConnection`
- **Responsibility:** Provides `Connection` objects to DAO classes.
- **Main Methods:**
  - `static Connection getConnection() throws SQLException`
  - `static void closeConnection(Connection conn)`
- **Relationships:** Used by all four DAO classes

---

### `NavigationManager`
- **Responsibility:** Manages the single JavaFX `Stage`; handles all screen transitions.
- **Main Methods:**
  - `static void init(Stage stage)`
  - `static void navigateTo(String fxmlFile, String title)`
  - `static void setPendingExam(Exam exam)`
  - `static Exam getPendingExam()` — retrieves and clears (one-time use)
  - `static Stage getStage()`
- **Relationships:** Used by all controllers; holds reference to `Exam` (pending handoff)

---

### `SessionManager`
- **Responsibility:** Stores the currently logged-in user and the active exam session in static fields.
- **Main Methods:**
  - `static void login(User user)` / `static void logout()`
  - `static User getCurrentUser()`
  - `static boolean isAdmin()` / `static boolean isStudent()`
  - `static void startExam(Exam exam)` / `static void endExam()`
  - `static boolean isInExam()`
- **Relationships:** Holds `User` and `Exam` references; used by all controllers and `AuthService`

---

### `FileHandler`
- **Responsibility:** Validates and copies user-uploaded files to the `uploads/` directory tree.
- **Main Methods:**
  - `static void initDirectories()`
  - `static String saveQuestionFile(File source) throws IOException`
  - `static String saveAnswerFile(File source) throws IOException`
  - `static String saveQuestionImage(File source) throws IOException`
  - `static boolean fileExists(String filePath)`
- **Relationships:** Used by `CreateExamController`, `EditExamController`, `ExamTakingController`

---

### `PasswordHasher`
- **Responsibility:** Wraps `jbcrypt` for BCrypt hashing.
- **Main Methods:**
  - `static String hash(String plainPassword)` — 12-round BCrypt
  - `static boolean verify(String plain, String hashed)`
  - `static boolean isHashed(String password)` — detects legacy plaintext
- **Relationships:** Used by `AuthService`

---

### `WebcamService`
- **Responsibility:** Opens the system webcam, pushes frames to the JavaFX UI, and optionally records JPEG frames to disk.
- **Main Methods:**
  - `boolean start(Consumer<Image> onFrame)` — starts background capture thread
  - `void startRecording(String examTitle)` — begins JPEG frame save to `uploads/webcam_recordings/`
  - `void stopRecording()`
  - `boolean isRecording()` / `boolean isRunning()`
  - `void stop()` — graceful shutdown
- **Relationships:** Used by `ExamTakingController`; uses `javafx.swing.SwingFXUtils`

---

## 4.5 Controller Classes (Summary)

| Controller | Key Dependencies | Navigates To |
|---|---|---|
| `LoginController` | `AuthService`, `NavigationManager` | AdminDashboard / StudentDashboard |
| `RegisterController` | `AuthService`, `NavigationManager` | Login |
| `AdminDashboardController` | `ExamDAO`, `SubmissionDAO`, `NavigationManager`, `SessionManager` | CreateExam, EditExam, ExamReview |
| `StudentDashboardController` | `ExamDAO`, `SubmissionDAO`, `NavigationManager`, `SessionManager` | ExamTaking, Result |
| `CreateExamController` | `ExamDAO`, `QuestionDAO`, `FileHandler`, `NavigationManager` | AdminDashboard |
| `EditExamController` | `ExamDAO`, `QuestionDAO`, `FileHandler`, `NavigationManager` | AdminDashboard |
| `ExamTakingController` | `QuestionDAO`, `SubmissionDAO`, `WebcamService`, `AIServiceFactory`, `FileHandler` | StudentDashboard |
| `ExamReviewController` | `ExamDAO`, `SubmissionDAO`, `QuestionDAO`, `NavigationManager` | AdminDashboard |
| `ResultController` | `SubmissionDAO`, `NavigationManager`, `SessionManager` | StudentDashboard |

---

## 4.6 Key Relationships Summary

```
User  ──< Submission >── Exam ──< Question
                              └── (questionFilePath: optional reference file)
Submission ──< submission_text_answers >── Question  (TEXT answers only)

AuthService     uses  ──► UserDAO, PasswordHasher, SessionManager
ExamTakingController uses ──► QuestionDAO, SubmissionDAO, WebcamService, AIServiceFactory
AIServiceFactory creates ──► OpenAIService / OllamaService
NavigationManager holds ──► pendingExam: Exam (one-time pass between screens)
SessionManager holds ──► currentUser: User, activeExam: Exam
```
