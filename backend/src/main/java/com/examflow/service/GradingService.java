package com.examflow.service;

import com.examflow.entity.AttemptEntity;
import com.examflow.entity.GradeEntity;
import com.examflow.mapper.AttemptMapper;
import com.examflow.mapper.GradeMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class GradingService {
    private static final Logger log = LoggerFactory.getLogger(GradingService.class);
    private final AttemptMapper attemptMapper;
    private final GradeMapper gradeMapper;
    private final GradingLeaseService leaseService;
    private final GradePersistenceService persistenceService;

    public GradingService(
            AttemptMapper attemptMapper,
            GradeMapper gradeMapper,
            GradingLeaseService leaseService,
            GradePersistenceService persistenceService) {
        this.attemptMapper = attemptMapper;
        this.gradeMapper = gradeMapper;
        this.leaseService = leaseService;
        this.persistenceService = persistenceService;
    }

    public GradeEntity grade(Long attemptId) {
        AttemptEntity before = attemptMapper.selectById(attemptId);
        if (before == null) {
            return null;
        }
        if ("GRADED".equals(before.getExamStatus())) {
            return gradeMapper.findByAttemptId(attemptId);
        }
        if (!"GRADING".equals(before.getExamStatus())) {
            return gradeMapper.findByAttemptId(attemptId);
        }
        String token = leaseService.acquire(attemptId);
        if (token == null) {
            return gradeMapper.findByAttemptId(attemptId);
        }
        try {
            return persistenceService.persist(attemptId, token);
        } catch (RuntimeException ex) {
            log.error("Grading failed for attempt {}", attemptId, ex);
            leaseService.releaseFailure(attemptId, token);
            return gradeMapper.findByAttemptId(attemptId);
        }
    }
}
