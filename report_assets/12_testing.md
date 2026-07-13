# 12. Testing

The Online Examination System is a desktop JavaFX application with no automated test suite in the current codebase. Testing is performed manually by running the application and exercising each functional module through the UI.

---

## 12.1 How to Set Up the Test Environment

Before testing, complete the following steps:

1. **Database setup:**
   ```bash
   mysql -u root -p < src/main/resources/database.sql
   ```
   This creates `online_exam_db` with seed users (`admin` / `admin123`, `student1` / `123456`) and two sample exams.

2. **Configure database connection** (if defaults differ):  
   Edit `src/main/resources/database.properties` — set `db.user` and `db.password`.

3. **Configure AI** (optional):  
   Edit `src/main/resources/ai.properties` — add an OpenAI key, or set `provider=ollama` for local testing.

4. **Run the application:**
   ```bash
   ./mvnw javafx:run
   ```

---

## 12.2 Test Accounts

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | Admin |
| `student1` | `123456` | Student |

Additional student accounts can be created via the registration screen.

---

## 12.3 Major Test Scenarios

### TS-01: Login — Valid Admin

| Step | Action | Expected Result |
|---|---|---|
| 1 | Enter `admin` / `admin123`, click Sign In | Navigates to Admin Dashboard |
| 2 | Verify welcome label | Shows "Welcome, admin (Admin)" |
| 3 | Verify tables | Exams table and Submissions table are visible and populated |

---

### TS-02: Login — Invalid Credentials

| Step | Action | Expected Result |
|---|---|---|
| 1 | Enter `admin` / `wrongpass`, click Sign In | Red error label appears: "Invalid username or password" |
| 2 | Enter empty username, click Sign In | Error label: "Please enter username and password" |

---

### TS-03: Student Registration

| Step | Action | Expected Result |
|---|---|---|
| 1 | Click "Create student account" on Login | Navigates to Register screen |
| 2 | Enter a new unique username, 6+ character password, matching confirm | Green success message, redirects to Login after 1.5 s |
| 3 | Enter a password < 6 chars | Error: "Password must be at least 6 characters" |
| 4 | Enter non-matching confirm password | Error: "Passwords do not match" |
| 5 | Register with an existing username | Error: "Username already taken" |

---

### TS-04: Create Exam (Admin)

| Step | Action | Expected Result |
|---|---|---|
| 1 | Click "Create" in Admin Dashboard | Navigates to Create Exam screen |
| 2 | Fill title, description, duration; add 3 MCQ questions with correct answers | Questions appear in ListView with summaries |
| 3 | Click Save | Confirmation dialog shown; form locks; exam appears in Admin Dashboard as DRAFT |
| 4 | Try saving with empty title | Error: "Title is required" |
| 5 | Try saving with no questions | Error: "Please add at least one question" |

---

### TS-05: Add TEXT Question to Exam

| Step | Action | Expected Result |
|---|---|---|
| 1 | In Create Exam, switch Question Type to "TEXT" | Options A–D fields hidden; only question text visible |
| 2 | Add the TEXT question | ListView shows "[TEXT]" tag in summary |
| 3 | Save the exam | Exam saves with mixed MCQ + TEXT questions |

---

### TS-06: Publish and Unpublish Exam

| Step | Action | Expected Result |
|---|---|---|
| 1 | Select a DRAFT exam, click Publish | Status column changes to PUBLISHED |
| 2 | Select the same exam, click Publish again | Status reverts to DRAFT |
| 3 | Log in as student | PUBLISHED exam appears in student's exam list; DRAFT does not |

---

### TS-07: Student Takes Exam (MCQ)

| Step | Action | Expected Result |
|---|---|---|
| 1 | Select published exam, click "Start Selected Exam" | Navigates to Exam Taking screen; timer starts |
| 2 | Answer all MCQ questions using radio buttons; navigate with Next/Previous | Answers are preserved when navigating back |
| 3 | Click Submit, confirm | Score is calculated automatically; redirected to Student Dashboard |
| 4 | Try starting the same exam again | Error: "You have already submitted this exam" |

---

### TS-08: Student Takes Exam (TEXT)

| Step | Action | Expected Result |
|---|---|---|
| 1 | Start an exam containing TEXT questions | TEXT question shows a TextArea, MCQ radio buttons hidden |
| 2 | Type an answer in the TextArea, navigate to another question and back | Answer is preserved |
| 3 | Submit | Score for MCQ portion is auto-calculated; TEXT questions set as pending |
| 4 | Admin reviews submission | TEXT answers visible in detail view; score field editable |

---

### TS-09: Timer Auto-Submit

| Step | Action | Expected Result |
|---|---|---|
| 1 | Create an exam with `time_limit_minutes = 1` (edit in DB for testing), start the exam | Timer shows "01:00" |
| 2 | Wait without submitting | At 00:00, exam auto-submits; student redirected to dashboard |
| 3 | Check Admin Dashboard | Submission record appears with auto-calculated score |

---

### TS-10: Admin Grades a Submission

| Step | Action | Expected Result |
|---|---|---|
| 1 | Click "Review & Grade" in Admin Dashboard | Navigates to Exam Review screen |
| 2 | Select a submission from the table | Detail panel shows student info, answer breakdown, current score |
| 3 | Enter a score (0–100), click Save Score | Status label confirms save; score updates in the table |
| 4 | Enter a score outside 0–100 | Error: "Score must be between 0 and 100" |

---

### TS-11: File Uploads

| Step | Action | Expected Result |
|---|---|---|
| 1 | In Create Exam, attach a PDF reference document | Label shows filename; file copied to `uploads/questions/` |
| 2 | During exam, click "View Question File" | File opens in OS default PDF viewer |
| 3 | Upload a question image (PNG) | Image displayed in question card during exam |
| 4 | Upload an answer image during exam | Image filename shown next to Upload button |
| 5 | Try uploading a file > 20 MB | Error: "File is too large (max 20 MB)" |

---

### TS-12: Webcam Proctoring

| Step | Action | Expected Result |
|---|---|---|
| 1 | Start an exam (webcam must be connected) | Live webcam feed appears in the right sidebar |
| 2 | Click "Start Recording" | Frames saved to `uploads/webcam_recordings/ExamName_timestamp/` |
| 3 | Click "Stop Recording" | Recording stops; frames remain on disk |
| 4 | Start exam with no webcam connected | Webcam area shows "Camera not available" status; exam proceeds normally |

---

### TS-13: AI Study Assistant

| Step | Action | Expected Result |
|---|---|---|
| 1 | During exam, click "AI Assistant ▼" | Floating chat window opens |
| 2 | Type a study question and press Enter | Response appears after 1–10 s; "Thinking…" placeholder shown while waiting |
| 3 | Ask follow-up questions | Conversation history maintained; AI recalls previous context |
| 4 | Click "Clear" | Chat history cleared |
| 5 | Submit the exam | AI panel closes automatically |
| 6 | Test with `ai.properties` missing or invalid key | AI button visible but shows error on first message |

---

### TS-14: Edit Exam with Existing Submissions

| Step | Action | Expected Result |
|---|---|---|
| 1 | Have a student submit the exam | Submission record exists in DB |
| 2 | Admin edits the exam: modifies question text of question #2 | Question #2 updated in DB; question ID unchanged |
| 3 | Admin views the submission in ExamReview | Submission answer for question #2 still displays correctly (same question ID) |
| 4 | Admin removes question #3, adds a new question | New question gets a new ID; old submission answers for Q3 no longer appear in review (deleted) |

---

### TS-15: Session Security

| Step | Action | Expected Result |
|---|---|---|
| 1 | Log in as student, start an exam, navigate back | Warning dialog: "Exam in progress. Leaving will not save your answers." |
| 2 | Log out during an active exam | SessionManager clears; student cannot resume the exam session |
| 3 | Open the Admin Dashboard URL manually when logged in as a student (simulated) | `initialize()` redirects to Login due to role check |

---

## 12.4 Regression Test Checklist After Code Changes

After any modification to the application, verify the following manually:

- [ ] Login works for both admin and student
- [ ] Student registration creates a new account and allows immediate login
- [ ] Admin can create, edit, publish, and delete exams
- [ ] Student dashboard shows only PUBLISHED exams
- [ ] Exam taking screen loads questions, timer starts, answers are saved on navigation
- [ ] Exam submission saves to DB with correct MCQ score
- [ ] Admin review screen shows correct answer breakdown
- [ ] Manual grading saves score and is visible to the student in Results
- [ ] File uploads are stored in correct subdirectory under `uploads/`
- [ ] No duplicate submission allowed for the same student + exam pair
