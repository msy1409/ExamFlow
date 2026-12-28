package com.examflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.examflow.entity.ExamQuestionEntity;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface ExamQuestionMapper extends BaseMapper<ExamQuestionEntity> {
    @Select("SELECT * FROM exam_questions WHERE exam_id = #{examId} ORDER BY sort_order")
    List<ExamQuestionEntity> findByExamId(@Param("examId") Long examId);
}
