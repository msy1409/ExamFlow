package com.examflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.examflow.entity.PaperQuestionEntity;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface PaperQuestionMapper extends BaseMapper<PaperQuestionEntity> {
    @Select("SELECT * FROM paper_questions WHERE paper_id = #{paperId} ORDER BY sort_order")
    List<PaperQuestionEntity> findByPaperId(@Param("paperId") Long paperId);
}
