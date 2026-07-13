# 5. Database Design

**Database name:** `online_exam_db`  
**Character set:** `utf8mb4` / `utf8_general_ci`  
**Schema file:** `src/main/resources/database.sql`  
**Migration file:** `src/main/resources/migrate_phase3.sql`

---

## 5.1 Tables Overview

| Table | Purpose | Phase introduced |
|---|---|---|
| `users` | Registered users (admins and students) | Phase 1 |
| `exams` | Exams created by admins | Phase 1 |
| `questions` | Questions belonging to exams | Phase 1 |
| `submissions` | Student exam submissions with scores | Phase 1 |
| `submission_text_answers` | Per-question text answers for TEXT questions | Phase 3 |

---

## 5.2 Table: `users`

| Column | Type | Nullable | Default | Notes |
|---|---|---|---|---|
| `user_id` | `INT` | NO | AUTO_INCREMENT | **PRIMARY KEY** |
| `username` | `VARCHAR(100)` | NO | — | UNIQUE constraint |
| `password` | `VARCHAR(255)` | NO | — | BCrypt hash (starts with `$2`) |
| `role` | `ENUM('ADMIN','STUDENT')` | NO | — | Role-based access control |

**Indexes:**
- `PRIMARY KEY (user_id)`
- `UNIQUE INDEX (username)`

**Seed data:**
```sql
('admin',   '<plaintext: admin123>',  'ADMIN')
('student1','<plaintext: 123456>',    'STUDENT')
```
Plaintext passwords are auto-upgraded to BCrypt on first login by `AuthService`.

---

## 5.3 Table: `exams`

| Column | Type | Nullable | Default | Notes |
|---|---|---|---|---|
| `id` | `INT` | NO | AUTO_INCREMENT | **PRIMARY KEY** |
| `title` | `VARCHAR(255)` | NO | — | |
| `description` | `TEXT` | YES | NULL | |
| `question_file_path` | `VARCHAR(500)` | YES | NULL | Path to optional reference document |
| `time_limit_minutes` | `INT` | YES | `30` | Exam duration in minutes |
| `status` | `ENUM('DRAFT','PUBLISHED')` | YES | `'DRAFT'` | Controls student visibility |
| `created_by` | `INT` | YES | NULL | FK → `users.user_id` |
| `created_at` | `TIMESTAMP` | YES | `CURRENT_TIMESTAMP` | Auto-set on insert |

**Foreign Keys:**
- `created_by` → `users.user_id` ON DELETE RESTRICT ON UPDATE RESTRICT

---

## 5.4 Table: `questions`

| Column | Type | Nullable | Default | Notes |
|---|---|---|---|---|
| `id` | `INT` | NO | AUTO_INCREMENT | **PRIMARY KEY** |
| `exam_id` | `INT` | NO | — | FK → `exams.id` |
| `question_text` | `TEXT` | NO | — | The question body |
| `option_a` | `VARCHAR(500)` | YES | `''` | MCQ option A |
| `option_b` | `VARCHAR(500)` | YES | `''` | MCQ option B |
| `option_c` | `VARCHAR(500)` | YES | `''` | MCQ option C |
| `option_d` | `VARCHAR(500)` | YES | `''` | MCQ option D |
| `correct_option` | `CHAR(1)` | YES | `'-'` | A, B, C, D, or `-` for TEXT |
| `question_order` | `INT` | YES | `1` | Display order (1-based) |
| `question_type` | `ENUM('MCQ','TEXT')` | YES | `'MCQ'` | Added in Phase 3 |
| `image_path` | `VARCHAR(500)` | YES | NULL | Path to question image (Phase 3) |

**Foreign Keys:**
- `exam_id` → `exams.id` ON DELETE CASCADE ON UPDATE CASCADE

**Notes:** Options A–D and `correct_option` are empty/`'-'` for TEXT questions.

---

## 5.5 Table: `submissions`

| Column | Type | Nullable | Default | Notes |
|---|---|---|---|---|
| `submission_id` | `INT` | NO | AUTO_INCREMENT | **PRIMARY KEY** |
| `student_id` | `INT` | NO | — | FK → `users.user_id` |
| `exam_id` | `INT` | NO | — | FK → `exams.id` |
| `answer_text` | `TEXT` | YES | NULL | MCQ: pipe-delimited `"q1:A\|q2:B\|..."` |
| `answer_image_path` | `VARCHAR(500)` | YES | NULL | Optional student image upload |
| `submit_time` | `TIMESTAMP` | YES | `CURRENT_TIMESTAMP` | Auto-set on insert |
| `score` | `INT` | YES | NULL | NULL = not yet graded |

**Foreign Keys:**
- `student_id` → `users.user_id` ON DELETE RESTRICT ON UPDATE RESTRICT
- `exam_id` → `exams.id` ON DELETE CASCADE ON UPDATE CASCADE

**Unique Constraint:**
- `UNIQUE (student_id, exam_id)` — prevents double submission

**Answer text format for MCQ:**
```
"1:A|2:C|3:B|4:D|5:A"
```
Each `qId:letter` pair separated by `|`. Parsed by `ExamReviewController.parseAnswers()`.

---

## 5.6 Table: `submission_text_answers` (Phase 3)

| Column | Type | Nullable | Default | Notes |
|---|---|---|---|---|
| `id` | `INT` | NO | AUTO_INCREMENT | **PRIMARY KEY** |
| `submission_id` | `INT` | NO | — | FK → `submissions.submission_id` |
| `question_id` | `INT` | NO | — | FK → `questions.id` |
| `text_answer` | `TEXT` | YES | NULL | Student's written answer |

**Foreign Keys:**
- `submission_id` → `submissions.submission_id` ON DELETE CASCADE ON UPDATE CASCADE
- `question_id` → `questions.id` ON DELETE CASCADE ON UPDATE CASCADE

**Unique Constraint:**
- `UNIQUE (submission_id, question_id)` — one answer per question per submission

---

## 5.7 Entity Relationship Diagram (Text)

```
users (1) ─────────────── (N) exams
  user_id                       created_by → user_id

users (1) ─────────────── (N) submissions
  user_id                       student_id → user_id

exams (1) ─────────────── (N) questions
  id                            exam_id → id

exams (1) ─────────────── (N) submissions
  id                            exam_id → id

submissions (1) ──────── (N) submission_text_answers
  submission_id                 submission_id → submission_id

questions (1) ──────────(N) submission_text_answers
  id                            question_id → id
```

---

## 5.8 Cascade Behaviour

| Delete parent | Cascades to |
|---|---|
| Delete `exams` row | Deletes all its `questions` (CASCADE) |
| Delete `exams` row | Deletes all its `submissions` (CASCADE) |
| Delete `submissions` row | Deletes all its `submission_text_answers` (CASCADE) |
| Delete `questions` row | Deletes related `submission_text_answers` (CASCADE) |
| Delete `users` row | **Blocked** if user has active exams or submissions (RESTRICT) |

---

## 5.9 Configuration

`src/main/resources/database.properties`:
```properties
db.host=127.0.0.1
db.port=3306
db.name=online_exam_db
db.user=root
db.password=
```

JDBC URL constructed by `DatabaseConnection.java`:
```
jdbc:mysql://127.0.0.1:3306/online_exam_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
```
