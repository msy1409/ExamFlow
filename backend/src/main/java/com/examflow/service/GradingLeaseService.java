package com.examflow.service;

import com.examflow.mapper.AttemptMapper;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GradingLeaseService {
    private final AttemptMapper attemptMapper;
    private final long leaseSeconds;
    private final int maxAttempts;

    public GradingLeaseService(
            AttemptMapper attemptMapper,
            @Value("${examflow.grading.lease-seconds}") long leaseSeconds,
            @Value("${examflow.grading.max-attempts}") int maxAttempts) {
        this.attemptMapper = attemptMapper;
        this.leaseSeconds = leaseSeconds;
        this.maxAttempts = maxAttempts;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public String acquire(Long attemptId) {
        String token = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();
        int changed =
                attemptMapper.acquireGradingLease(attemptId, token, now, now.minusSeconds(leaseSeconds), maxAttempts);
        if (changed == 1) {
            return token;
        }
        attemptMapper.markGradingFailed(attemptId, maxAttempts, now.minusSeconds(leaseSeconds), now);
        return null;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void releaseFailure(Long attemptId, String token) {
        LocalDateTime now = LocalDateTime.now();
        attemptMapper.releaseGradingLease(attemptId, token, maxAttempts, now);
    }
}
