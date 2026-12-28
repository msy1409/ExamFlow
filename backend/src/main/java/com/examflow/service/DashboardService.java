package com.examflow.service;

import com.examflow.security.AuthContext;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {
    private final JdbcTemplate jdbc;

    public DashboardService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Object> dashboard() {
        return switch (AuthContext.get().role()) {
            case ADMIN -> admin();
            case TEACHER -> teacher();
            case STUDENT -> student();
        };
    }

    private Map<String, Object> admin() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userTotal", count("SELECT COUNT(*) FROM users"));
        result.put("teacherTotal", count("SELECT COUNT(*) FROM users WHERE role='TEACHER'"));
        result.put("studentTotal", count("SELECT COUNT(*) FROM users WHERE role='STUDENT'"));
        result.put("examTotal", count("SELECT COUNT(*) FROM exams"));
        result.put(
                "examStatus",
                jdbc.queryForList("SELECT status, COUNT(*) count FROM exams GROUP BY status ORDER BY status"));
        result.put(
                "roleDistribution",
                jdbc.queryForList("SELECT role name, COUNT(*) value FROM users GROUP BY role ORDER BY role"));
        return result;
    }

    private Map<String, Object> teacher() {
        long teacherId = AuthContext.get().id();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put(
                "questionTotal", count("SELECT COUNT(*) FROM questions WHERE deleted=0 AND created_by=?", teacherId));
        result.put("paperTotal", count("SELECT COUNT(*) FROM papers WHERE deleted=0 AND created_by=?", teacherId));
        result.put("examTotal", count("SELECT COUNT(*) FROM exams WHERE created_by=?", teacherId));
        result.put(
                "publishedTotal",
                count("SELECT COUNT(*) FROM exams WHERE created_by=? AND status='PUBLISHED'", teacherId));
        result.put(
                "assignedTotal",
                count(
                        "SELECT COUNT(*) FROM exam_students es JOIN exams e ON e.id=es.exam_id WHERE e.created_by=?",
                        teacherId));
        result.put(
                "submittedTotal",
                count(
                        """
                        SELECT COUNT(*) FROM attempts a JOIN exams e ON e.id=a.exam_id
                         WHERE e.created_by=? AND a.exam_status='GRADED'
                        """,
                        teacherId));
        result.put(
                "averageScore",
                jdbc.queryForObject(
                        """
                        SELECT COALESCE(ROUND(AVG(g.score),2),0) FROM grades g
                        JOIN exams e ON e.id=g.exam_id WHERE e.created_by=?
                        """,
                        java.math.BigDecimal.class,
                        teacherId));
        result.put(
                "questionType",
                jdbc.queryForList(
                        """
                        SELECT type name, COUNT(*) value FROM questions
                         WHERE deleted=0 AND created_by=? GROUP BY type ORDER BY type
                        """,
                        teacherId));
        result.put(
                "examSummaries",
                jdbc.queryForList(
                        """
                        SELECT e.id, e.title, e.status,
                               COUNT(DISTINCT es.student_id) assigned,
                               COUNT(DISTINCT CASE WHEN a.exam_status='GRADED' THEN a.id END) submitted,
                               COALESCE(ROUND(AVG(g.score),2),0) averageScore
                          FROM exams e
                          LEFT JOIN exam_students es ON es.exam_id=e.id
                          LEFT JOIN attempts a ON a.exam_id=e.id
                          LEFT JOIN grades g ON g.attempt_id=a.id
                         WHERE e.created_by=?
                         GROUP BY e.id,e.title,e.status
                         ORDER BY e.created_at DESC LIMIT 10
                        """,
                        teacherId));
        return result;
    }

    private Map<String, Object> student() {
        long studentId = AuthContext.get().id();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put(
                "assignedTotal",
                count(
                        """
                        SELECT COUNT(*) FROM exam_students es JOIN exams e ON e.id=es.exam_id
                         WHERE es.student_id=? AND e.status IN ('PUBLISHED','CLOSED','CANCELLED')
                        """,
                        studentId));
        result.put(
                "completedTotal",
                count("SELECT COUNT(*) FROM attempts WHERE student_id=? AND exam_status='GRADED'", studentId));
        result.put(
                "inProgressTotal",
                count("SELECT COUNT(*) FROM attempts WHERE student_id=? AND exam_status='IN_PROGRESS'", studentId));
        result.put(
                "averageScore",
                jdbc.queryForObject(
                        "SELECT COALESCE(ROUND(AVG(score),2),0) FROM grades WHERE student_id=?",
                        java.math.BigDecimal.class,
                        studentId));
        result.put("wrongTotal", count("SELECT COUNT(*) FROM wrong_questions WHERE student_id=?", studentId));
        result.put(
                "recentExams",
                jdbc.queryForList(
                        """
                        SELECT e.id examId,e.title,e.status examStatus,a.exam_status attemptStatus,
                               g.score,g.passed,g.graded_at gradedAt,e.start_time startTime,e.end_time endTime
                          FROM exam_students es
                          JOIN exams e ON e.id=es.exam_id
                          LEFT JOIN attempts a ON a.exam_id=e.id AND a.student_id=es.student_id
                          LEFT JOIN grades g ON g.attempt_id=a.id
                         WHERE es.student_id=? AND e.status<>'DRAFT'
                         ORDER BY e.start_time DESC LIMIT 8
                        """,
                        studentId));
        result.put(
                "scoreTrend",
                jdbc.queryForList(
                        """
                        SELECT e.title, g.score, g.graded_at gradedAt
                          FROM grades g JOIN exams e ON e.id=g.exam_id
                         WHERE g.student_id=? ORDER BY g.graded_at LIMIT 20
                        """,
                        studentId));
        return result;
    }

    private long count(String sql, Object... args) {
        Long value = jdbc.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }
}
