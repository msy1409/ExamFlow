package com.examflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("exam_students")
public class ExamStudentEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long examId;
    private Long studentId;
}
