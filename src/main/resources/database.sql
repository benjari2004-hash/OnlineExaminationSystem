-- ============================================================
-- Online Examination System — Database
-- MySQL 8.x  |  utf8mb4
--
-- Column names in this file MUST match the DAO classes exactly.
-- Run once:  mysql -u root -p < src/main/resources/database.sql
-- ============================================================

DROP DATABASE IF EXISTS online_exam_db;
CREATE DATABASE online_exam_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE online_exam_db;

-- ------------------------------------------------------------
-- users
-- ------------------------------------------------------------
CREATE TABLE users (
    user_id  INT          NOT NULL AUTO_INCREMENT,
    username VARCHAR(100) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role     ENUM('ADMIN','STUDENT') NOT NULL,
    PRIMARY KEY (user_id),
    UNIQUE KEY uq_username (username)
);

-- ------------------------------------------------------------
-- exams
-- ------------------------------------------------------------
CREATE TABLE exams (
    id                 INT          NOT NULL AUTO_INCREMENT,
    title              VARCHAR(255) NOT NULL,
    description        TEXT,
    question_file_path VARCHAR(500),
    time_limit_minutes INT          NOT NULL DEFAULT 30,
    status             ENUM('DRAFT','PUBLISHED') NOT NULL DEFAULT 'DRAFT',
    created_by         INT          NOT NULL,
    created_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_exams_created_by
        FOREIGN KEY (created_by) REFERENCES users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE
);

-- ------------------------------------------------------------
-- questions
--   question_type: MCQ = multiple-choice (auto-graded)
--                  TEXT = open-ended (manual grading by admin)
--   image_path:    optional per-question image shown to students
-- ------------------------------------------------------------
CREATE TABLE questions (
    id             INT          NOT NULL AUTO_INCREMENT,
    exam_id        INT          NOT NULL,
    question_text  TEXT         NOT NULL,
    option_a       VARCHAR(500) NOT NULL DEFAULT '',
    option_b       VARCHAR(500) NOT NULL DEFAULT '',
    option_c       VARCHAR(500) NOT NULL DEFAULT '',
    option_d       VARCHAR(500) NOT NULL DEFAULT '',
    correct_option CHAR(1)      NOT NULL DEFAULT '-',
    question_order INT          NOT NULL DEFAULT 1,
    question_type  ENUM('MCQ','TEXT') NOT NULL DEFAULT 'MCQ',
    image_path     VARCHAR(500)        DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_questions_exam
        FOREIGN KEY (exam_id) REFERENCES exams(id)
        ON DELETE CASCADE ON UPDATE CASCADE
);

-- ------------------------------------------------------------
-- submissions
-- ON DELETE CASCADE on exam_id: deleting an exam removes its
-- submissions automatically (no FK error in the admin panel).
-- ------------------------------------------------------------
CREATE TABLE submissions (
    submission_id     INT       NOT NULL AUTO_INCREMENT,
    student_id        INT       NOT NULL,
    exam_id           INT       NOT NULL,
    answer_text       TEXT,
    answer_image_path VARCHAR(500),
    submit_time       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    score             INT       DEFAULT NULL,
    PRIMARY KEY (submission_id),
    UNIQUE KEY uq_student_exam (student_id, exam_id),
    CONSTRAINT fk_sub_student
        FOREIGN KEY (student_id) REFERENCES users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_sub_exam
        FOREIGN KEY (exam_id) REFERENCES exams(id)
        ON DELETE CASCADE ON UPDATE CASCADE
);

-- ------------------------------------------------------------
-- Seed users
-- ------------------------------------------------------------
INSERT INTO users (username, password, role)
SELECT 'admin', 'admin123', 'ADMIN'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'admin');

INSERT INTO users (username, password, role)
SELECT 'student1', '123456', 'STUDENT'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'student1');

-- ------------------------------------------------------------
-- Seed exams  (PUBLISHED so students see them on first login)
-- ------------------------------------------------------------
INSERT INTO exams (title, description, time_limit_minutes, status, created_by)
SELECT 'Sample Mathematics Exam',
       'Basic algebra and arithmetic questions.',
       30, 'PUBLISHED', 1
WHERE NOT EXISTS (SELECT 1 FROM exams WHERE title = 'Sample Mathematics Exam');

INSERT INTO exams (title, description, time_limit_minutes, status, created_by)
SELECT 'General Knowledge Quiz',
       'Five general knowledge questions.',
       20, 'PUBLISHED', 1
WHERE NOT EXISTS (SELECT 1 FROM exams WHERE title = 'General Knowledge Quiz');

-- Phase 3 migration (for EXISTING databases — skip if running database.sql fresh):
-- ALTER TABLE questions ADD COLUMN question_type ENUM('MCQ','TEXT') NOT NULL DEFAULT 'MCQ';
-- ALTER TABLE questions ADD COLUMN image_path VARCHAR(500) DEFAULT NULL;
-- CREATE TABLE IF NOT EXISTS submission_text_answers (
--     id INT AUTO_INCREMENT PRIMARY KEY, submission_id INT NOT NULL, question_id INT NOT NULL, text_answer TEXT,
--     UNIQUE KEY uq_sub_q (submission_id, question_id),
--     CONSTRAINT fk_sta_sub FOREIGN KEY (submission_id) REFERENCES submissions(submission_id) ON DELETE CASCADE,
--     CONSTRAINT fk_sta_q   FOREIGN KEY (question_id)   REFERENCES questions(id) ON DELETE CASCADE
-- );

-- ------------------------------------------------------------
-- submission_text_answers  (open-ended answers, one row per question per submission)
-- ------------------------------------------------------------
CREATE TABLE submission_text_answers (
    id            INT  NOT NULL AUTO_INCREMENT,
    submission_id INT  NOT NULL,
    question_id   INT  NOT NULL,
    text_answer   TEXT,
    PRIMARY KEY (id),
    UNIQUE KEY uq_sub_q (submission_id, question_id),
    CONSTRAINT fk_sta_sub FOREIGN KEY (submission_id) REFERENCES submissions(submission_id) ON DELETE CASCADE,
    CONSTRAINT fk_sta_q   FOREIGN KEY (question_id)   REFERENCES questions(id)              ON DELETE CASCADE
);

-- ------------------------------------------------------------
-- Seed questions for exam 1 (Sample Mathematics Exam)
-- ------------------------------------------------------------
INSERT INTO questions (exam_id, question_text, option_a, option_b, option_c, option_d, correct_option, question_order)
SELECT 1, 'What is 15 + 27?', '40', '42', '43', '41', 'B', 1
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE exam_id = 1 AND question_order = 1);

INSERT INTO questions (exam_id, question_text, option_a, option_b, option_c, option_d, correct_option, question_order)
SELECT 1, 'What is 144 divided by 12?', '11', '12', '13', '14', 'B', 2
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE exam_id = 1 AND question_order = 2);

INSERT INTO questions (exam_id, question_text, option_a, option_b, option_c, option_d, correct_option, question_order)
SELECT 1, 'Solve for x:  2x + 6 = 14', 'x = 3', 'x = 5', 'x = 4', 'x = 6', 'C', 3
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE exam_id = 1 AND question_order = 3);

INSERT INTO questions (exam_id, question_text, option_a, option_b, option_c, option_d, correct_option, question_order)
SELECT 1, 'What is 7 multiplied by 8?', '54', '56', '58', '60', 'B', 4
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE exam_id = 1 AND question_order = 4);

INSERT INTO questions (exam_id, question_text, option_a, option_b, option_c, option_d, correct_option, question_order)
SELECT 1, 'What is 25% of 200?', '40', '45', '50', '55', 'C', 5
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE exam_id = 1 AND question_order = 5);

-- ------------------------------------------------------------
-- Seed questions for exam 2 (General Knowledge Quiz)
-- ------------------------------------------------------------
INSERT INTO questions (exam_id, question_text, option_a, option_b, option_c, option_d, correct_option, question_order)
SELECT 2, 'What is the capital of France?', 'London', 'Berlin', 'Paris', 'Rome', 'C', 1
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE exam_id = 2 AND question_order = 1);

INSERT INTO questions (exam_id, question_text, option_a, option_b, option_c, option_d, correct_option, question_order)
SELECT 2, 'How many planets are in the Solar System?', '7', '8', '9', '10', 'B', 2
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE exam_id = 2 AND question_order = 2);

INSERT INTO questions (exam_id, question_text, option_a, option_b, option_c, option_d, correct_option, question_order)
SELECT 2, 'What is the chemical symbol for water?', 'O2', 'CO2', 'H2', 'H2O', 'D', 3
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE exam_id = 2 AND question_order = 3);

INSERT INTO questions (exam_id, question_text, option_a, option_b, option_c, option_d, correct_option, question_order)
SELECT 2, 'Who wrote Romeo and Juliet?', 'Charles Dickens', 'Jane Austen', 'William Shakespeare', 'Geoffrey Chaucer', 'C', 4
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE exam_id = 2 AND question_order = 4);

INSERT INTO questions (exam_id, question_text, option_a, option_b, option_c, option_d, correct_option, question_order)
SELECT 2, 'What is the largest ocean on Earth?', 'Atlantic Ocean', 'Arctic Ocean', 'Indian Ocean', 'Pacific Ocean', 'D', 5
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE exam_id = 2 AND question_order = 5);
