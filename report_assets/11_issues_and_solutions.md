# 11. Issues and Solutions

The following are real implementation problems encountered during development, along with the solutions that were applied.

---

## Issue 1: Plaintext Passwords in Seed Data After BCrypt Was Added

**Problem:**  
The database seed script (`database.sql`) contained hardcoded plaintext passwords (`admin123`, `123456`) inserted at setup time. After `PasswordHasher` and `jbcrypt` were introduced, these legacy records in the `users` table would fail to authenticate because `BCrypt.checkpw()` expects a `$2`-prefixed hash.

**Solution:**  
`AuthService.login()` checks whether the stored password starts with `$2` using `PasswordHasher.isHashed()`. If it does not (legacy plaintext), the method falls back to a direct string comparison. On success, it immediately re-hashes the password with BCrypt and calls `UserDAO.updatePassword()` to overwrite the plaintext in the DB. From that point forward, future logins for that user use BCrypt. This zero-downtime migration required no schema change and no batch script.

**Location:** `AuthService.java` — `login()` method

---

## Issue 2: Double Submission Race Condition

**Problem:**  
`ExamTakingController` has two independent submission triggers: the student clicking the "Submit" button and the countdown timer reaching zero and calling `autoSubmit()`. In certain timing scenarios (student clicks at the exact moment the timer fires), both could attempt to call `SubmissionDAO.insert()` for the same `(student_id, exam_id)` pair.

**Solution:**  
A two-layer guard was implemented:

- **Layer 1 (in-memory):** A `boolean submitted` instance field is set to `true` at the very start of `doSubmit()`. Both the manual and timer paths check this flag first. Because JavaFX is single-threaded on the FX application thread, the flag check and set happen atomically from the FX thread's perspective.
- **Layer 2 (database):** The `submissions` table has a `UNIQUE (student_id, exam_id)` constraint. Even if Layer 1 were somehow bypassed, the second `INSERT` would throw a SQL exception, which `SubmissionDAO.insert()` converts to an `IllegalStateException`.

**Location:** `ExamTakingController.java` — `doSubmit()` and `autoSubmit()`; `SubmissionDAO.java` — `insert()`

---

## Issue 3: Question IDs Orphaned During Exam Edit

**Problem:**  
When an admin edits an exam and removes or re-adds questions, a naive implementation would delete all existing questions and re-insert them. This would assign new `id` values to questions. Any `Submission.answer_text` values stored as `"oldId:A|..."` would then point to non-existent or wrong question IDs, breaking both auto-grading and the review display.

**Solution:**  
`EditExamController.handleSave()` uses a three-way sync algorithm:

1. Load current DB question IDs into a `Set<Integer>`.
2. For each question in the in-memory `pendingQuestions` list:
   - If the question already has a DB `id > 0`: **update** the existing row in place (preserves the ID).
   - If `id == 0` (newly added): **insert** and get a new ID.
3. Any ID that was in the DB set but not in the updated list: **delete** selectively.

This preserves all existing question IDs and keeps saved answer maps valid.

**Location:** `EditExamController.java` — `handleSave()`; `QuestionDAO.java` — `update()`, `insert()`, `deleteById()`

---

## Issue 4: HTTP/2 ALPN Handshake Failure with OpenAI API

**Problem:**  
When `OpenAIService` first called `https://api.openai.com/v1/chat/completions`, the JVM's default `HttpClient` attempted HTTP/2 negotiation via ALPN (Application-Layer Protocol Negotiation). The `javafx-maven-plugin` JVM configuration combined with certain SSL provider states caused this TLS extension to fail, resulting in a `javax.net.ssl.SSLHandshakeException` before any actual API request was made.

**Solution:**  
`HttpClient` is constructed with an explicit `.version(HttpClient.Version.HTTP_1_1)` constraint, bypassing HTTP/2 negotiation entirely. Additionally, the Maven plugin launch config adds:

```xml
<jvmArg>-Djdk.httpclient.allowRestrictedHeaders=host</jvmArg>
```

This forces plain HTTP/1.1 for all AI API calls, which is fully supported by OpenAI, OpenRouter, and Ollama.

**Location:** `OpenAIService.java` — `HttpClient` construction; `pom.xml` — `<jvmArgs>` in `javafx-maven-plugin`

---

## Issue 5: Phase 3 Column Compatibility (Backward-Compatible DAO)

**Problem:**  
When Phase 3 added `question_type` and `image_path` columns to the `questions` table, existing deployed databases from Phase 1/2 did not have these columns. Calling `ResultSet.getString("question_type")` on an older database would throw `SQLException: Column 'question_type' not found`.

**Solution:**  
`QuestionDAO.mapRow()` wraps the Phase 3 column reads in a `try/catch(SQLException)` block. If the column is absent, the exception is silently caught and the `Question` is populated with safe defaults (`QuestionType.MCQ` and `imagePath = null`). A similar pattern is used in `SubmissionDAO.findTextAnswersBySubmission()`, which returns an empty `Map` if the `submission_text_answers` table does not exist yet.

**Location:** `QuestionDAO.java` — `mapRow()`; `SubmissionDAO.java` — `findTextAnswersBySubmission()`

---

## Issue 6: Webcam Frame Delivery After Controller Teardown

**Problem:**  
`WebcamService` runs a background daemon thread that calls `Platform.runLater(() -> frameConsumer.accept(image))` to push each frame to the UI. If the exam is submitted and `NavigationManager.navigateTo()` replaces the scene before all queued `Platform.runLater()` callbacks drain, the old `ExamTakingController`'s `frameConsumer` lambda (which references `webcamView` — a now-detached `ImageView`) could still fire, causing a `NullPointerException` or silent update to a garbage-collected UI node.

**Solution:**  
`WebcamService.stop()` sets `frameConsumer = null` **before** requesting thread shutdown. The capture thread checks `frameConsumer != null` before calling it. The field is declared `volatile` so the null assignment from the FX thread is immediately visible to the capture thread without requiring a lock.

**Location:** `WebcamService.java` — `stop()`, `startCaptureThread()`

---

## Issue 7: AI Chat "Thinking" Placeholder Replacement

**Problem:**  
AI API calls take 1–10 seconds. During this time the chat `TextArea` must show a placeholder so the student knows a response is coming. But `TextArea.appendText()` is additive — there is no built-in "replace last line" operation in JavaFX.

**Solution:**  
When a message is sent, the method appends `"AI: ⏳ Thinking…\n"` as a literal string. When the response arrives, `replaceInChat()` calls `chatHistoryArea.getText()`, performs a `String.replace(placeholder, replacement)`, and calls `chatHistoryArea.setText(newText)`. This replaces the placeholder in-place in the text content. While `setText` resets scroll position, a `chatHistoryArea.positionCaret(chatHistoryArea.getLength())` call scrolls back to the bottom.

**Location:** `ExamTakingController.java` — `sendAiMessage()`, `replaceInChat()`

---

## Issue 8: Stale Exam Status on Publish Toggle

**Problem:**  
The admin dashboard caches exam objects in the `TableView` observable list. If an exam is selected in the table and the admin clicks "Publish/Unpublish", the `Exam` object in memory may have a stale `status` field (e.g., the exam was modified in another session). Toggling based on the cached status would flip to the wrong value.

**Solution:**  
`AdminDashboardController.handlePublishExam()` re-fetches the exam from the database via `ExamDAO.findById(examId)` immediately before computing the toggle, rather than reading `selectedExam.getStatus()` from the table's cached model. The toggle is then applied to the freshly-loaded status.

**Location:** `AdminDashboardController.java` — `handlePublishExam()`
