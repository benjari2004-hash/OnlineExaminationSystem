# 9. Report Figures

The following diagrams are recommended for the final Course Design II report.  
This file describes what each diagram should contain — **no images are generated here**.

---

## Figure 1: Use Case Diagram

**Purpose:** Shows what each type of user can do in the system.

**Actors:**
- `Student` — registers, logs in, takes exams, views results, uses AI assistant
- `Admin` — logs in, manages exams, manages questions, reviews submissions, grades submissions

**Use Cases to include:**

*Student actor:*
- Register Account
- Log In
- View Available Exams
- Start Exam
- Answer MCQ Question
- Answer TEXT Question
- Upload Answer Image
- View Question Image
- View Reference File
- Submit Exam
- View Results
- Chat with AI Assistant
- Toggle Webcam Recording

*Admin actor:*
- Log In
- Create Exam
- Edit Exam
- Publish / Unpublish Exam
- Delete Exam
- Add Question (MCQ / TEXT)
- Attach Question Image
- Attach Reference Document
- View All Submissions
- Review Submission Detail
- Grade Submission (manual score)
- View Student Answer Image

**Include/extend relationships (optional):**
- "Start Exam" `<<include>>` "Verify No Prior Submission"
- "Submit Exam" `<<include>>` "Auto-Calculate MCQ Score"
- "Grade Submission" `<<extend>>` "View Answer Image"

**Tool suggestion:** draw.io, PlantUML (`@startuml ... @enduml`), Lucidchart

---

## Figure 2: ER Diagram (Entity-Relationship)

**Purpose:** Shows the database structure with entities, attributes, and relationships.

**Entities and key attributes:**

| Entity | Key Attributes |
|---|---|
| `users` | user_id (PK), username, password, role |
| `exams` | id (PK), title, description, time_limit_minutes, status, created_by (FK) |
| `questions` | id (PK), exam_id (FK), question_text, option_a–d, correct_option, question_type, image_path |
| `submissions` | submission_id (PK), student_id (FK), exam_id (FK), answer_text, score, submit_time |
| `submission_text_answers` | id (PK), submission_id (FK), question_id (FK), text_answer |

**Relationships:**
- `users` (1) ── creates ──(N) `exams` (via `created_by`)
- `users` (1) ── submits ──(N) `submissions` (via `student_id`)
- `exams` (1) ── contains ──(N) `questions` (via `exam_id`)
- `exams` (1) ── has ──(N) `submissions` (via `exam_id`)
- `submissions` (1) ── has ──(N) `submission_text_answers` (via `submission_id`)
- `questions` (1) ── answered by ──(N) `submission_text_answers` (via `question_id`)

**Important constraints to show:**
- `UNIQUE (users.username)`
- `UNIQUE (submissions.student_id, submissions.exam_id)`
- `UNIQUE (submission_text_answers.submission_id, submission_text_answers.question_id)`
- CASCADE deletes from `exams` to `questions` and `submissions`

**Tool suggestion:** MySQL Workbench (reverse-engineer from live DB), draw.io, dbdiagram.io

---

## Figure 3: Class Diagram

**Purpose:** Shows the main Java classes, their fields, methods, and relationships.

**Classes to include:**
- Models: `User`, `Exam`, `Question`, `Submission`, `Role` (enum), `Exam.Status` (enum), `Question.QuestionType` (enum)
- DAOs: `UserDAO`, `ExamDAO`, `QuestionDAO`, `SubmissionDAO`
- Services: `AuthService`, `AIService` (interface), `OpenAIService`, `OllamaService`, `AIServiceFactory`, `ChatMessage` (record)
- Utils: `DatabaseConnection`, `NavigationManager`, `SessionManager`, `FileHandler`, `PasswordHasher`, `WebcamService`
- Controllers (simplified — only class names and key dependencies, full method lists will clutter the diagram)

**Key relationships to draw:**
- `AuthService` → uses → `UserDAO`, `PasswordHasher`, `SessionManager`
- `ExamTakingController` → uses → `QuestionDAO`, `SubmissionDAO`, `WebcamService`, `AIServiceFactory`
- `AIServiceFactory` → creates → `OpenAIService` / `OllamaService`
- `OpenAIService` → implements → `AIService`
- `OllamaService` → implements → `AIService`, wraps → `OpenAIService`
- `Submission` → associated with → `User` (studentId), `Exam` (examId)
- `Question` → belongs to → `Exam` (examId)
- All DAOs → use → `DatabaseConnection`

**Tip:** Show only public methods in the diagram. Include field types but skip trivial getters/setters.

**Tool suggestion:** draw.io (UML class diagram shapes), PlantUML, IntelliJ built-in diagram

---

## Figure 4: System Architecture Diagram

**Purpose:** Shows the layered architecture of the application.

**Layers to show (top to bottom):**

```
┌─────────────────────────────┐
│     Presentation Layer      │
│   FXML (9 screens) + CSS    │
└─────────┬───────────────────┘
          │
┌─────────▼───────────────────┐
│      Controller Layer       │
│    9 Controller Classes     │
└─────────┬───────────────────┘
          │
┌─────────▼───────────────────┐
│       Service Layer         │
│  AuthService  AIService     │
└─────────┬───────────────────┘
          │
┌─────────▼───────────────────┐
│         DAO Layer           │
│ UserDAO ExamDAO             │
│ QuestionDAO SubmissionDAO   │
└─────────┬───────────────────┘
          │  JDBC
┌─────────▼───────────────────┐
│      MySQL Database         │
│     online_exam_db          │
└─────────────────────────────┘

Side components (cross-cutting):
 SessionManager  NavigationManager
 FileHandler     PasswordHasher
 WebcamService → local disk (uploads/)
 AIServiceFactory → External API (OpenAI / Ollama)
```

**Tool suggestion:** draw.io, PowerPoint, Excalidraw

---

## Figure 5 (Optional): Navigation Flow Diagram

**Purpose:** Shows how screens connect to each other.

**Navigation paths to show:**
- Login → AdminDashboard → CreateExam → AdminDashboard
- Login → AdminDashboard → EditExam → AdminDashboard
- Login → AdminDashboard → ExamReview → AdminDashboard
- Login → StudentDashboard → ExamTaking → StudentDashboard
- Login → StudentDashboard → Result → StudentDashboard
- Login → Register → Login

**Tool suggestion:** draw.io (flowchart), Figma

---

## Summary

| Figure | Type | Priority | Tool |
|---|---|---|---|
| Use Case Diagram | UML behavioral | High | draw.io / PlantUML |
| ER Diagram | Database | High | MySQL Workbench / dbdiagram.io |
| Class Diagram | UML structural | High | draw.io / IntelliJ |
| System Architecture | Architecture | High | draw.io / Excalidraw |
| Navigation Flow | Flowchart | Optional | draw.io |
