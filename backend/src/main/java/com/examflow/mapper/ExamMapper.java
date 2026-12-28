package com.examflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.examflow.entity.ExamEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface ExamMapper extends BaseMapper<ExamEntity> {
    @Select("SELECT * FROM exams WHERE id = #{id} FOR UPDATE")
    ExamEntity findByIdForUpdate(@Param("id") Long id);
}
