package com.examflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.examflow.entity.ExamStudentEntity;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface ExamStudentMapper extends BaseMapper<ExamStudentEntity> {
    @Select("SELECT student_id FROM exam_students WHERE exam_id = #{examId} ORDER BY student_id")
    List<Long> findStudentIds(@Param("examId") Long examId);
}
