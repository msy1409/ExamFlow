package com.examflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.examflow.entity.AttemptAnswerEntity;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface AttemptAnswerMapper extends BaseMapper<AttemptAnswerEntity> {
    @Select("SELECT * FROM attempt_answers WHERE attempt_id = #{attemptId} AND question_id = #{questionId}")
    AttemptAnswerEntity findOne(@Param("attemptId") Long attemptId, @Param("questionId") Long questionId);

    @Select("SELECT * FROM attempt_answers WHERE attempt_id = #{attemptId} ORDER BY question_id")
    List<AttemptAnswerEntity> findByAttemptId(@Param("attemptId") Long attemptId);

    @Update(
            """
            UPDATE attempt_answers
               SET answer_content = #{answer}, answer_version = answer_version + 1, updated_at = CURRENT_TIMESTAMP(3)
             WHERE id = #{id} AND answer_version = #{expectedVersion}
            """)
    int updateAnswer(
            @Param("id") Long id, @Param("answer") String answer, @Param("expectedVersion") Long expectedVersion);
}
