package com.examflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.examflow.entity.GradeEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface GradeMapper extends BaseMapper<GradeEntity> {
    @Select("SELECT * FROM grades WHERE attempt_id = #{attemptId}")
    GradeEntity findByAttemptId(@Param("attemptId") Long attemptId);
}
