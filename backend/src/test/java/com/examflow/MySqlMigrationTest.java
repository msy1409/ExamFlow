package com.examflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(
        properties = {
            "examflow.jwt.secret=integration-test-secret-at-least-thirty-two-bytes",
            "examflow.scheduler.auto-submit-delay-ms=3600000",
            "examflow.scheduler.grading-recovery-delay-ms=3600000",
            "spring.datasource.hikari.connection-timeout=120000",
            "spring.datasource.hikari.initialization-fail-timeout=120000",
            "springdoc.api-docs.enabled=false"
        })
class MySqlMigrationTest {
    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4.5")
            .withDatabaseName("examflow_test")
            .withUsername("test")
            .withPassword("test-only-password")
            .withEnv("MYSQL_INITDB_SKIP_TZINFO", "1")
            .withUrlParam("connectTimeout", "120000")
            .withUrlParam("socketTimeout", "120000")
            .withConnectTimeoutSeconds(900)
            .withStartupTimeout(Duration.ofMinutes(15));

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.flyway.locations", () -> "filesystem:../database/migrations");
    }

    @Autowired
    JdbcTemplate jdbc;

    @Test
    @Transactional
    void migrationsCreateSchemaAndUniqueGradeConstraintHoldsInRealMysql() {
        Integer tableCount = jdbc.queryForObject(
                """
                SELECT COUNT(*)
                  FROM information_schema.tables
                 WHERE table_schema = DATABASE()
                   AND table_name IN (
                       'users','questions','papers','paper_questions','exams',
                       'exam_students','exam_questions','attempts','attempt_answers',
                       'grades','wrong_questions','audit_logs')
                """,
                Integer.class);
        assertTrue(tableCount != null && tableCount == 12);

        Long teacherId = insertAndReturnId(
                """
                INSERT INTO users(username,password_hash,real_name,role,enabled)
                VALUES ('it_teacher','$2a$12$not-used-by-auth-in-this-test','Integration Teacher','TEACHER',TRUE)
                """);
        Long studentId = insertAndReturnId(
                """
                INSERT INTO users(username,password_hash,real_name,role,enabled)
                VALUES ('it_student','$2a$12$not-used-by-auth-in-this-test','Integration Student','STUDENT',TRUE)
                """);
        Long paperId = insertAndReturnId(
                """
                INSERT INTO papers(name,created_by,duration_minutes,pass_score,total_score)
                VALUES ('Integration Paper',%d,30,6,10)
                """
                        .formatted(teacherId));
        Long examId = insertAndReturnId(
                """
                INSERT INTO exams(
                    paper_id,title,created_by,start_time,end_time,duration_minutes,pass_score,total_score
                ) VALUES (
                    %d,'Integration Exam',%d,NOW(),DATE_ADD(NOW(),INTERVAL 1 HOUR),30,6,10
                )
                """
                        .formatted(paperId, teacherId));
        Long attemptId = insertAndReturnId(
                """
                INSERT INTO attempts(exam_id,student_id,started_at,deadline_at)
                VALUES (%d,%d,NOW(),DATE_ADD(NOW(),INTERVAL 30 MINUTE))
                """
                        .formatted(examId, studentId));

        String gradeSql =
                """
                INSERT INTO grades(attempt_id,exam_id,student_id,score,passed,breakdown_json)
                VALUES (%d,%d,%d,10,TRUE,JSON_ARRAY())
                """
                        .formatted(attemptId, examId, studentId);
        jdbc.update(gradeSql);
        assertThrows(DuplicateKeyException.class, () -> jdbc.update(gradeSql));
        assertEquals(
                1, jdbc.queryForObject("SELECT COUNT(*) FROM grades WHERE attempt_id = ?", Integer.class, attemptId));
    }

    private Long insertAndReturnId(String sql) {
        jdbc.update(sql);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }
}
