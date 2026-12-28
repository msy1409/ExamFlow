package com.examflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.examflow.entity.AttemptEntity;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface AttemptMapper extends BaseMapper<AttemptEntity> {
    @Select("SELECT * FROM attempts WHERE exam_id = #{examId} AND student_id = #{studentId}")
    AttemptEntity findByExamAndStudent(@Param("examId") Long examId, @Param("studentId") Long studentId);

    @Select("SELECT * FROM attempts WHERE id = #{id} FOR UPDATE")
    AttemptEntity findByIdForUpdate(@Param("id") Long id);

    @Update(
            """
            UPDATE attempts
               SET exam_status = 'GRADING', submitted_at = COALESCE(submitted_at, #{now}),
                   grading_status = 'PENDING', updated_at = #{now}
             WHERE id = #{id} AND exam_status = 'IN_PROGRESS'
            """)
    int transitionToGrading(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Update(
            """
            UPDATE attempts
               SET grading_started_at = #{now}, grading_attempts = grading_attempts + 1,
                   grading_lease_token = #{token}, grading_status = 'PROCESSING',
                   updated_at = #{now}
             WHERE id = #{id} AND exam_status = 'GRADING'
               AND grading_attempts < #{maxAttempts}
               AND (grading_lease_token IS NULL OR grading_started_at < #{staleBefore})
            """)
    int acquireGradingLease(
            @Param("id") Long id,
            @Param("token") String token,
            @Param("now") LocalDateTime now,
            @Param("staleBefore") LocalDateTime staleBefore,
            @Param("maxAttempts") int maxAttempts);

    @Update(
            """
            UPDATE attempts
               SET exam_status = 'GRADED', total_score = #{score}, passed = #{passed},
                   grading_status = 'COMPLETED', grading_lease_token = NULL, updated_at = #{now}
             WHERE id = #{id} AND exam_status = 'GRADING' AND grading_lease_token = #{token}
            """)
    int completeGrading(
            @Param("id") Long id,
            @Param("token") String token,
            @Param("score") java.math.BigDecimal score,
            @Param("passed") boolean passed,
            @Param("now") LocalDateTime now);

    @Update(
            """
            UPDATE attempts
               SET exam_status = CASE
                       WHEN grading_attempts >= #{maxAttempts} THEN 'GRADING_FAILED'
                       ELSE exam_status
                   END,
                   grading_status = CASE
                       WHEN grading_attempts >= #{maxAttempts} THEN 'ABANDONED'
                       ELSE 'FAILED'
                   END,
                   grading_lease_token = NULL, updated_at = #{now}
             WHERE id = #{id} AND exam_status = 'GRADING' AND grading_lease_token = #{token}
            """)
    int releaseGradingLease(
            @Param("id") Long id,
            @Param("token") String token,
            @Param("maxAttempts") int maxAttempts,
            @Param("now") LocalDateTime now);

    @Update(
            """
            UPDATE attempts
               SET grading_status = 'ABANDONED', exam_status = 'GRADING_FAILED',
                   grading_lease_token = NULL, updated_at = #{now}
             WHERE id = #{id} AND exam_status = 'GRADING' AND grading_attempts >= #{maxAttempts}
               AND (grading_lease_token IS NULL OR grading_started_at < #{staleBefore})
            """)
    int markGradingFailed(
            @Param("id") Long id,
            @Param("maxAttempts") int maxAttempts,
            @Param("staleBefore") LocalDateTime staleBefore,
            @Param("now") LocalDateTime now);

    @Select(
            """
            SELECT id FROM attempts
             WHERE (exam_status = 'IN_PROGRESS' AND deadline_at <= #{now})
                OR (exam_status = 'GRADING'
                    AND (grading_lease_token IS NULL OR grading_started_at < #{staleBefore}))
             ORDER BY id LIMIT 100
            """)
    List<Long> findRecoverableIds(@Param("now") LocalDateTime now, @Param("staleBefore") LocalDateTime staleBefore);
}
