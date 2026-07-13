# 10. Implementation Summary

The following 7 methods are the most important to explain in depth in the Course Design II report.  
They represent the core logic of the system and demonstrate the key technical decisions made during development.

---

## Method 1: `AuthService.login()` — Authentication with Auto-Upgrade

**File:** `src/main/java/com/exam/service/AuthService.java`

**Why it matters:**  
This is the entry gate to the entire system. It solves a real migration problem: the original seed data had plaintext passwords, but the system was upgraded to BCrypt. The method handles both cases transparently.

**Logic summary:**
1. Validate that username and password are non-empty
2. Call `UserDAO.findByUsername()` — throw if user not found
3. Check `PasswordHasher.isHashed(storedPassword)`:
   - If **not hashed**: compare plaintext directly; if match → hash it with `PasswordHasher.hash()` and call `UserDAO.updatePassword()` to upgrade the DB record
   - If **hashed**: call `PasswordHasher.verify(plain, hash)` — BCrypt internal comparison
4. On success: call `SessionManager.login(user)` and return the `User`

**Key design decision:**  
The auto-upgrade pattern means the system migrated from plaintext to BCrypt with zero downtime and no admin intervention. Every user who logs in once gets their password silently upgraded.

---

## Method 2: `ExamTakingController.doSubmit()` — Core Submission Logic

**File:** `src/main/java/com/exam/controller/ExamTakingController.java`

**Why it matters:**  
This is the most critical method in the student flow. It must be atomic-enough to avoid data corruption, handle both MCQ and TEXT question types, calculate the score, and clean up all resources.

**Logic summary:**
1. **Double-submit guard:** Check `submitted` flag (in-memory) AND `SubmissionDAO.hasSubmitted()` (in DB) — throw if already submitted
2. Set `submitted = true` immediately (prevents race conditions from timer + manual submit firing simultaneously)
3. **Auto-grade MCQ:** Iterate over `questions`; for MCQ questions, compare `answers.get(q.getId())` with `q.getCorrectOption()`; count correct answers
4. Calculate `score = (correct * 100) / total`
5. Build `answerText` string: `"qId:option|qId:option|..."` from MCQ answers map
6. Create `Submission` object and call `SubmissionDAO.insert()`
7. If any TEXT answers exist: call `SubmissionDAO.insertTextAnswers(submissionId, textAnswers)` (batch insert to `submission_text_answers`)
8. Stop webcam (`WebcamService.stop()`), stop timer, close AI panel
9. Call `SessionManager.endExam()` to release the exam lock
10. Navigate to `StudentDashboard.fxml`

**Key design decision:**  
The dual-layer double-submit guard (in-memory flag + DB unique constraint) protects against the race condition where the countdown timer fires `autoSubmit()` at the same moment the student clicks "Submit". The DB unique index is the final backstop.

---

## Method 3: `ExamTakingController.startTimer()` — Countdown Timer

**File:** `src/main/java/com/exam/controller/ExamTakingController.java`

**Why it matters:**  
The timer enforces the time limit of the exam. It drives both the visual countdown and the automatic submission. It uses JavaFX `Timeline` — not a raw thread — to remain on the FX thread safely.

**Logic summary:**
1. Create a `Timeline` with a `KeyFrame` that fires every 1 second
2. On each tick: decrement `secondsRemaining`, call `updateTimerLabel()` (formats MM:SS)
3. At defined milestones, show a warning via `showStatus()`: 5 minutes, 1 minute, 30 seconds, 10 seconds
4. When `secondsRemaining <= 60`: add CSS class `timer-warning` to the timer label (turns it red)
5. When `secondsRemaining == 0`: call `autoSubmit()` (which calls `doSubmit()`)
6. `Timeline.setCycleCount(Animation.INDEFINITE)` — runs until stopped manually or by submission

**Key design decision:**  
JavaFX `Timeline` fires on the FX application thread, so UI updates inside the handler are safe without `Platform.runLater()`. A raw `java.util.Timer` would require explicit FX-thread dispatch for every UI update.

---

## Method 4: `EditExamController.handleSave()` — Question Sync Algorithm

**File:** `src/main/java/com/exam/controller/EditExamController.java`

**Why it matters:**  
Editing an exam is more complex than creating one because existing student answers must not be orphaned. The method performs a careful three-way merge rather than a naive "delete all and re-insert".

**Logic summary:**
1. Validate form inputs (same as Create)
2. Update `Exam` row via `ExamDAO.update()`
3. Fetch the current DB question IDs for this exam: `QuestionDAO.findByExam(examId)` → build `Set<Integer> dbIds`
4. Walk the in-memory `pendingQuestions` list:
   - If `q.getId() > 0` (existing question): call `QuestionDAO.update(q)` and remove its ID from `dbIds`
   - If `q.getId() == 0` (new question): call `QuestionDAO.insert(q)`
5. For any ID still remaining in `dbIds` (questions removed from the form): call `QuestionDAO.deleteById(id)`
6. Show confirmation and lock the form

**Key design decision:**  
Preserving existing question IDs means that a `Submission.answer_text` like `"3:A|4:B"` still maps correctly to question IDs 3 and 4 after the edit. A delete-all-and-reinsert approach would have broken all previously saved answers.

---

## Method 5: `OpenAIService.chat()` — AI HTTP Client Without a Library

**File:** `src/main/java/com/exam/service/OpenAIService.java`

**Why it matters:**  
The entire AI integration is built from scratch using only `java.net.http.HttpClient` — no `gson`, no `jackson`, no OpenAI SDK. This demonstrates a deep understanding of HTTP and JSON at the protocol level.

**Logic summary:**
1. Trim chat history to the last 10 messages (prevents token overflow on long sessions)
2. Manually build a JSON string for the `/v1/chat/completions` request body:
   - System message: "You are a helpful study assistant…"
   - History messages (role + content)
   - Current user message
3. Build `HttpRequest` with POST method, `Content-Type: application/json`, `Authorization: Bearer {apiKey}`, optional extra headers (for OpenRouter)
4. Force HTTP/1.1 (`HttpClient.Version.HTTP_1_1`) to avoid ALPN negotiation failure with Cloudflare
5. Send request with 60-second timeout
6. Check response status code; map 401/403/404/429/5xx to human-readable error messages
7. Call `extractContent(responseBody)` — custom JSON string parser to pull `choices[0].message.content`
8. Return the assistant's reply

**Key design decision:**  
HTTP/1.1 is forced because `javafx-maven-plugin` uses a non-standard JVM configuration that causes HTTP/2 ALPN negotiation to fail against OpenAI's Cloudflare CDN. The fix was discovered through runtime SSL diagnostic exceptions.

---

## Method 6: `ExamReviewController.buildAnswerDisplay()` — Rich Answer Formatter

**File:** `src/main/java/com/exam/controller/ExamReviewController.java`

**Why it matters:**  
This method consolidates data from three sources — the `questions` table, MCQ answers in `submissions.answer_text`, and TEXT answers in `submission_text_answers` — into a single human-readable review. It demonstrates realistic multi-table data integration.

**Logic summary:**
1. Load questions for this exam via `QuestionDAO.findByExam(examId)`
2. Parse MCQ answers from `submission.getAnswerText()` using `parseAnswers()` — splits `"q1:A|q2:B|..."` into `Map<Integer, Character>`
3. Load TEXT answers via `SubmissionDAO.findTextAnswersBySubmission(submissionId)` → `Map<Integer, String>`
4. For each question in order:
   - Display question number and text
   - If MCQ: show all 4 options, mark student's choice with `[SELECTED]`, mark correct option with `✓ CORRECT`; flag wrong answers
   - If TEXT: display student's text answer; note it requires manual grading
5. Append MCQ score line: `"MCQ Score: X / Y correct (Z%)"`
6. If any TEXT questions present: append `"Open-ended questions require manual grading."`
7. Return the full formatted string (displayed in a read-only `TextArea`)

**Key design decision:**  
The method handles the case where `submission_text_answers` doesn't exist (pre-Phase 3 databases) because `SubmissionDAO.findTextAnswersBySubmission()` returns an empty map silently on `SQLException`. This backward-compatibility shim was essential for smooth phase transitions.

---

## Method 7: `WebcamService.start()` — Background Capture Thread

**File:** `src/main/java/com/exam/util/WebcamService.java`

**Why it matters:**  
Webcam capture is inherently blocking. Running it on the FX thread would freeze the UI. This method demonstrates correct multi-threaded design: blocking I/O on a daemon thread, JavaFX frame delivery on the FX thread, and volatile fields for cross-thread state.

**Logic summary:**
1. Call `Webcam.getDefault()` — returns `null` if no camera is found; return `false` in that case
2. Set resolution to 320×240 via `webcam.setViewSize(new Dimension(320, 240))`
3. Open the webcam: `webcam.open()`
4. Start `captureThread` (daemon thread):
   - Loop while `running == true`
   - Call `webcam.getImage()` → `BufferedImage` (blocks until next frame)
   - If `recording == true`: call `saveFrameToDisk(img)` (writes JPEG via `ImageIO`)
   - Convert to JavaFX `Image`: `SwingFXUtils.toFXImage(img, null)`
   - If `frameConsumer != null`: `Platform.runLater(() -> frameConsumer.accept(fxImage))`
   - Sleep 100 ms to cap frame rate at ~10 fps
5. Return `true`

**Key design decision:**  
`frameConsumer` is declared `volatile` so the `stop()` method can set it to `null` from the FX thread while the capture thread is running — preventing the thread from delivering frames to a controller that has already been garbage collected. This subtle volatile usage avoids a class of UI-after-close NullPointerExceptions.
