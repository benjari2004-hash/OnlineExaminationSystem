# 8. Screenshots List

The table below lists every FXML screen and specifies exactly what screenshot to take for the final report.

---

## Screen 1 — Login (`Login.fxml`)

**Controller:** `LoginController`

**What to screenshot:**
- The full application window showing the two-column login layout
- Left panel: the app logo (concentric circles), application name "Online Exam System", and tagline
- Right panel: the white card with "Welcome back" heading, username field, password field, and "Sign In" button
- **Variant A:** Empty form (initial state)
- **Variant B:** Form with an error message shown in the red error label (e.g., "Invalid username or password")

**Label in report:** *Figure X: Login Screen*

---

## Screen 2 — Registration (`Register.fxml`)

**Controller:** `RegisterController`

**What to screenshot:**
- Full window: same two-column layout as login
- Right panel showing "Create an account" heading, three fields (username, password, confirm password), and "Create Account" button
- **Variant A:** Empty form
- **Variant B:** Success message (green label) after successful registration
- **Variant C:** Error message (red label) for validation failure (e.g., passwords do not match)

**Label in report:** *Figure X: Student Registration Screen*

---

## Screen 3 — Admin Dashboard (`AdminDashboard.fxml`)

**Controller:** `AdminDashboardController`

**What to screenshot:**
- Full window with both tables visible
- Top bar showing "Welcome, admin (Admin)" and "Sign Out" button
- **Exams table** populated with at least 2–3 exams showing different statuses (DRAFT, PUBLISHED)
- **Submissions table** below showing at least 1–2 student submissions with scores
- Action buttons visible: Create, Edit, Publish, Delete, Review & Grade

**Label in report:** *Figure X: Admin Dashboard*

---

## Screen 4 — Create Exam (`CreateExam.fxml`)

**Controller:** `CreateExamController`

**What to screenshot:**
- Full window with the split panel visible
- **Left panel:** filled-in exam title, description, and duration
- **Right panel:** question builder with a question typed in, MCQ options A–D filled, correct answer selected
- The question list (`ListView`) showing 1–2 already-added question summaries
- **Variant A:** MCQ question type selected (options visible)
- **Variant B:** TEXT question type selected (options hidden, only text area visible)

**Label in report:** *Figure X: Exam Creation Screen*

---

## Screen 5 — Edit Exam (`EditExam.fxml`)

**Controller:** `EditExamController`

**What to screenshot:**
- Same layout as Create Exam, but pre-populated with an existing exam's data
- At least 2–3 existing questions shown in the `ListView`
- The heading should show the exam is being edited (e.g., "Edit Exam — [ID: 1]")

**Label in report:** *Figure X: Exam Edit Screen*

---

## Screen 6 — Student Dashboard (`StudentDashboard.fxml`)

**Controller:** `StudentDashboardController`

**What to screenshot:**
- Full window showing both tables
- **Available Exams table** with at least 1 published exam visible
- **My Results table** below (can be empty for a new student, or populated if submissions exist)
- Welcome label: "Welcome, student1"
- "Start Selected Exam" button visible

**Label in report:** *Figure X: Student Dashboard*

---

## Screen 7 — Exam Taking (`ExamTaking.fxml`)

**Controller:** `ExamTakingController`

**This screen needs multiple screenshots:**

- **7A — MCQ Question View:** A question with 4 radio button options visible; one option selected; timer showing time remaining; question counter ("Question 2 / 5"); webcam feed visible in the right sidebar
- **7B — TEXT Question View:** Same layout but MCQ options hidden and a `TextArea` shown for the open-ended answer
- **7C — Timer Warning:** Timer label turned red (≤60 seconds remaining)
- **7D — AI Assistant Panel:** The floating AI chat window open alongside the exam, showing a conversation thread
- **7E — Question Image:** A question with an image displayed above the answer options

**Label in report:** *Figure X: Exam Taking Screen (MCQ)*, *Figure X+1: Exam Taking Screen (TEXT)*, etc.

---

## Screen 8 — Exam Review / Grading (`ExamReview.fxml`)

**Controller:** `ExamReviewController`

**What to screenshot:**
- Full window with the submission table populated
- A submission selected in the table with its detail view expanded on the right
- **Answer detail panel** showing: student name, exam title, the formatted answer review (MCQ answers with ✓/✗ markers, TEXT answers shown as free text)
- Score field filled in, "Save Score" button visible
- **Variant:** With an answer image displayed in the image view below the text

**Label in report:** *Figure X: Exam Review and Grading Screen*

---

## Screen 9 — Results (`Result.fxml`)

**Controller:** `ResultController`

**What to screenshot:**
- Full window showing the KPI row at the top: "Total Submitted", "Graded", "Pending" counters
- Results table below with at least 1–2 rows showing exam name, score percentage, and submission timestamp
- **Variant A:** All exams graded (no "Pending" rows)
- **Variant B:** One exam showing "Pending grading" in the score column

**Label in report:** *Figure X: Student Results Screen*

---

## Summary Table

| # | Screen | FXML | Suggested Variants |
|---|---|---|---|
| 1 | Login | `Login.fxml` | Empty form + error state |
| 2 | Registration | `Register.fxml` | Empty + success + error |
| 3 | Admin Dashboard | `AdminDashboard.fxml` | Populated tables |
| 4 | Create Exam | `CreateExam.fxml` | MCQ mode + TEXT mode |
| 5 | Edit Exam | `EditExam.fxml` | Pre-populated form |
| 6 | Student Dashboard | `StudentDashboard.fxml` | With published exams |
| 7 | Exam Taking | `ExamTaking.fxml` | MCQ + TEXT + Timer red + AI panel |
| 8 | Exam Review | `ExamReview.fxml` | With answer detail + score |
| 9 | Results | `Result.fxml` | Graded + pending rows |
