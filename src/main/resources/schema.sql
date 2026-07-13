-- ============================================================
-- Online Examination System — Schema Reference
-- This file is kept for reference only.
-- The authoritative file that must be run is database.sql.
--
-- Column names here match database.sql and all DAO classes.
-- ============================================================

-- users
--   PK: user_id  (UserDAO reads "user_id")
CREATE TABLE users (
    user_id  INT          NOT NULL AUTO_INCREMENT,
    username VARCHAR(100) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role     ENUM('ADMIN','STUDENT') NOT NULL,
    PRIMARY KEY (user_id),
    UNIQUE KEY uq_username (username)
);

-- exams
--   PK: id  (ExamDAO reads "id")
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

-- questions
--   PK: id  (QuestionDAO reads "id")
--   question_type: MCQ = multiple-choice (auto-graded); TEXT = open-ended (manual grading)
--   image_path:    optional per-question image for students to see while answering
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

-- submissions
--   PK: submission_id  (SubmissionDAO reads "submission_id")
--   answer_text:       MCQ answers encoded as "questionId:option|..." pipe-delimited pairs
--   answer_image_path: optional single image attached by student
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

-- submission_text_answers
--   Stores open-ended (TEXT question) answers per question per submission.
--   MCQ answers remain in submissions.answer_text (pipe-delimited).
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
