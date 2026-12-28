CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    real_name VARCHAR(80) NOT NULL,
    email VARCHAR(120) NULL,
    role VARCHAR(20) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_users_username (username),
    UNIQUE KEY uk_users_email (email),
    KEY idx_users_role_enabled (role, enabled),
    CONSTRAINT chk_users_role CHECK (role IN ('ADMIN','TEACHER','STUDENT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE questions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    content TEXT NOT NULL,
    type VARCHAR(20) NOT NULL,
    options_json JSON NOT NULL,
    correct_answer_json JSON NOT NULL,
    analysis TEXT NULL,
    category VARCHAR(100) NOT NULL,
    difficulty VARCHAR(20) NOT NULL,
    created_by BIGINT NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    KEY idx_questions_owner_deleted (created_by, deleted),
    KEY idx_questions_filter (category, type, difficulty, deleted),
    CONSTRAINT fk_questions_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT chk_questions_type CHECK (type IN ('SINGLE','MULTIPLE','TRUE_FALSE')),
    CONSTRAINT chk_questions_difficulty CHECK (difficulty IN ('EASY','MEDIUM','HARD'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE papers (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(160) NOT NULL,
    description VARCHAR(500) NULL,
    created_by BIGINT NOT NULL,
    duration_minutes INT NOT NULL,
    pass_score DECIMAL(10,2) NOT NULL,
    total_score DECIMAL(10,2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    KEY idx_papers_owner_deleted (created_by, deleted),
    CONSTRAINT fk_papers_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT chk_papers_duration CHECK (duration_minutes BETWEEN 1 AND 600),
    CONSTRAINT chk_papers_pass CHECK (pass_score >= 0 AND total_score > 0 AND pass_score <= total_score)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE paper_questions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    paper_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    score DECIMAL(10,2) NOT NULL,
    sort_order INT NOT NULL,
    UNIQUE KEY uk_paper_question (paper_id, question_id),
    UNIQUE KEY uk_paper_sort (paper_id, sort_order),
    CONSTRAINT fk_paper_questions_paper FOREIGN KEY (paper_id) REFERENCES papers(id),
    CONSTRAINT fk_paper_questions_question FOREIGN KEY (question_id) REFERENCES questions(id),
    CONSTRAINT chk_paper_question_score CHECK (score > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE exams (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    paper_id BIGINT NOT NULL,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(500) NULL,
    created_by BIGINT NOT NULL,
    start_time DATETIME(3) NOT NULL,
    end_time DATETIME(3) NOT NULL,
    duration_minutes INT NOT NULL,
    pass_score DECIMAL(10,2) NOT NULL,
    total_score DECIMAL(10,2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    published_at DATETIME(3) NULL,
    cancelled_at DATETIME(3) NULL,
    closed_at DATETIME(3) NULL,
    KEY idx_exams_owner_status (created_by, status),
    KEY idx_exams_status_time (status, start_time, end_time),
    CONSTRAINT fk_exams_paper FOREIGN KEY (paper_id) REFERENCES papers(id),
    CONSTRAINT fk_exams_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT chk_exams_time CHECK (end_time > start_time),
    CONSTRAINT chk_exams_duration CHECK (duration_minutes BETWEEN 1 AND 600),
    CONSTRAINT chk_exams_scores CHECK (pass_score >= 0 AND total_score > 0 AND pass_score <= total_score),
    CONSTRAINT chk_exams_status CHECK (status IN ('DRAFT','PUBLISHED','CANCELLED','CLOSED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE exam_students (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    exam_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    UNIQUE KEY uk_exam_student (exam_id, student_id),
    KEY idx_exam_students_student (student_id, exam_id),
    CONSTRAINT fk_exam_students_exam FOREIGN KEY (exam_id) REFERENCES exams(id),
    CONSTRAINT fk_exam_students_student FOREIGN KEY (student_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE exam_questions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    exam_id BIGINT NOT NULL,
    original_question_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    type VARCHAR(20) NOT NULL,
    options_json JSON NOT NULL,
    correct_answer_json JSON NOT NULL,
    analysis TEXT NULL,
    score DECIMAL(10,2) NOT NULL,
    sort_order INT NOT NULL,
    UNIQUE KEY uk_exam_question_sort (exam_id, sort_order),
    KEY idx_exam_questions_original (original_question_id),
    CONSTRAINT fk_exam_questions_exam FOREIGN KEY (exam_id) REFERENCES exams(id),
    CONSTRAINT chk_exam_questions_score CHECK (score > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE attempts (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    exam_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    started_at DATETIME(3) NOT NULL,
    deadline_at DATETIME(3) NOT NULL,
    submitted_at DATETIME(3) NULL,
    exam_status VARCHAR(30) NOT NULL DEFAULT 'IN_PROGRESS',
    grading_started_at DATETIME(3) NULL,
    grading_attempts INT NOT NULL DEFAULT 0,
    grading_lease_token CHAR(36) NULL,
    grading_status VARCHAR(30) NULL,
    total_score DECIMAL(10,2) NULL,
    passed BOOLEAN NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_attempt_exam_student (exam_id, student_id),
    KEY idx_attempt_status_deadline (exam_status, deadline_at),
    KEY idx_attempt_grading_recovery (exam_status, grading_started_at),
    CONSTRAINT fk_attempts_exam FOREIGN KEY (exam_id) REFERENCES exams(id),
    CONSTRAINT fk_attempts_student FOREIGN KEY (student_id) REFERENCES users(id),
    CONSTRAINT chk_attempt_status CHECK (exam_status IN ('IN_PROGRESS','SUBMITTED','GRADING','GRADED','GRADING_FAILED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE attempt_answers (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    attempt_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    answer_content JSON NULL,
    correct BOOLEAN NULL,
    score DECIMAL(10,2) NULL,
    answer_version BIGINT NOT NULL DEFAULT 0,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_attempt_answer (attempt_id, question_id),
    CONSTRAINT fk_attempt_answers_attempt FOREIGN KEY (attempt_id) REFERENCES attempts(id),
    CONSTRAINT fk_attempt_answers_question FOREIGN KEY (question_id) REFERENCES exam_questions(id),
    CONSTRAINT chk_attempt_answers_version CHECK (answer_version >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE grades (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    attempt_id BIGINT NOT NULL,
    exam_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    score DECIMAL(10,2) NOT NULL,
    passed BOOLEAN NOT NULL,
    breakdown_json JSON NOT NULL,
    graded_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_grades_attempt (attempt_id),
    KEY idx_grades_exam_score (exam_id, score),
    KEY idx_grades_student (student_id, graded_at),
    CONSTRAINT fk_grades_attempt FOREIGN KEY (attempt_id) REFERENCES attempts(id),
    CONSTRAINT fk_grades_exam FOREIGN KEY (exam_id) REFERENCES exams(id),
    CONSTRAINT fk_grades_student FOREIGN KEY (student_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE wrong_questions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    attempt_id BIGINT NOT NULL,
    exam_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    type VARCHAR(20) NOT NULL,
    options_json JSON NOT NULL,
    correct_answer_json JSON NOT NULL,
    analysis TEXT NULL,
    user_answer_json JSON NULL,
    score DECIMAL(10,2) NOT NULL,
    max_score DECIMAL(10,2) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_wrong_attempt_question (attempt_id, question_id),
    KEY idx_wrong_student (student_id, created_at),
    CONSTRAINT fk_wrong_student FOREIGN KEY (student_id) REFERENCES users(id),
    CONSTRAINT fk_wrong_attempt FOREIGN KEY (attempt_id) REFERENCES attempts(id),
    CONSTRAINT fk_wrong_exam FOREIGN KEY (exam_id) REFERENCES exams(id),
    CONSTRAINT fk_wrong_question FOREIGN KEY (question_id) REFERENCES exam_questions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE audit_logs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    actor_id BIGINT NULL,
    action VARCHAR(80) NOT NULL,
    resource_type VARCHAR(50) NOT NULL,
    resource_id BIGINT NULL,
    detail_json JSON NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_audit_resource (resource_type, resource_id),
    KEY idx_audit_actor_time (actor_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

