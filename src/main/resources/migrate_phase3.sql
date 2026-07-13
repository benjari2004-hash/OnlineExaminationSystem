-- ============================================================
-- Phase 3 Migration — run this ONCE against your existing DB.
-- Safe to run multiple times (IF NOT EXISTS / IF NOT COLUMN).
-- ============================================================
USE online_exam_db;

-- 1. Add question_type if it doesn't already exist
SET @col_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME   = 'questions'
      AND COLUMN_NAME  = 'question_type'
);
SET @sql = IF(@col_exists = 0,
    "ALTER TABLE questions ADD COLUMN question_type ENUM('MCQ','TEXT') NOT NULL DEFAULT 'MCQ' AFTER question_order",
    "SELECT 'question_type column already exists'");
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. Add image_path if it doesn't already exist
SET @col_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME   = 'questions'
      AND COLUMN_NAME  = 'image_path'
);
SET @sql = IF(@col_exists = 0,
    "ALTER TABLE questions ADD COLUMN image_path VARCHAR(500) DEFAULT NULL AFTER question_type",
    "SELECT 'image_path column already exists'");
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3. Create submission_text_answers table if it doesn't exist
CREATE TABLE IF NOT EXISTS submission_text_answers (
    id            INT  NOT NULL AUTO_INCREMENT,
    submission_id INT  NOT NULL,
    question_id   INT  NOT NULL,
    text_answer   TEXT,
    PRIMARY KEY (id),
    UNIQUE KEY uq_sub_q (submission_id, question_id),
    CONSTRAINT fk_sta_sub FOREIGN KEY (submission_id)
        REFERENCES submissions(submission_id) ON DELETE CASCADE,
    CONSTRAINT fk_sta_q   FOREIGN KEY (question_id)
        REFERENCES questions(id)              ON DELETE CASCADE
);

-- Verify
SELECT
    COLUMN_NAME,
    COLUMN_TYPE,
    COLUMN_DEFAULT,
    IS_NULLABLE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME   = 'questions'
ORDER BY ORDINAL_POSITION;

SELECT 'submission_text_answers exists:' AS check_name,
       COUNT(*) AS table_count
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME   = 'submission_text_answers';
