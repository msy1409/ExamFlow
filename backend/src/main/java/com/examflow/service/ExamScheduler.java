package com.examflow.service;

import com.examflow.entity.AttemptEntity;
import com.examflow.mapper.AttemptMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ExamScheduler {
    private static final Logger log = LoggerFactory.getLogger(ExamScheduler.class);
    private final AttemptMapper attemptMapper;
    private final AttemptLifecycleService lifecycleService;
    private final GradingService gradingService;
    private final JdbcTemplate jdbcTemplate;
    private final long leaseSeconds;

    public ExamScheduler(
            AttemptMapper attemptMapper,
            AttemptLifecycleService lifecycleService,
            GradingService gradingService,
            JdbcTemplate jdbcTemplate,
            @Value("${examflow.grading.lease-seconds}") long leaseSeconds) {
        this.attemptMapper = attemptMapper;
        this.lifecycleService = lifecycleService;
        this.gradingService = gradingService;
        this.jdbcTemplate = jdbcTemplate;
        this.leaseSeconds = leaseSeconds;
    }

    @Scheduled(fixedDelayString = "${examflow.scheduler.auto-submit-delay-ms}")
    public void recoverExpiredAndInterruptedAttempts() {
        LocalDateTime now = LocalDateTime.now();
        List<Long> ids = attemptMapper.findRecoverableIds(now, now.minusSeconds(leaseSeconds));
        for (Long id : ids) {
            try {
                AttemptEntity current = attemptMapper.selectById(id);
                if (current == null) {
                    continue;
                }
                if ("IN_PROGRESS".equals(current.getExamStatus())) {
                    lifecycleService.beginSubmission(id, null);
                }
                gradingService.grade(id);
            } catch (RuntimeException ex) {
                log.error("Scheduled attempt recovery failed for {}", id, ex);
            }
        }
    }

    @Scheduled(fixedDelay = 60000, initialDelay = 10000)
    public void closeFinishedExams() {
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(
                """
                UPDATE exams e
                   SET e.status = 'CLOSED', e.closed_at = COALESCE(e.closed_at, ?),
                       e.updated_at = ?
                 WHERE e.status = 'PUBLISHED' AND e.end_time <= ?
                   AND NOT EXISTS (
                       SELECT 1 FROM attempts a
                        WHERE a.exam_id = e.id
                          AND a.exam_status IN ('IN_PROGRESS','GRADING')
                   )
                """,
                now,
                now,
                now);
    }
}
