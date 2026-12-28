package com.examflow.controller;

import com.examflow.common.ApiResponse;
import com.examflow.common.PageResult;
import com.examflow.dto.ExamDtos.ExamRequest;
import com.examflow.dto.ExamDtos.ExamView;
import com.examflow.dto.ExamDtos.StudentExamView;
import com.examflow.security.RequireRole;
import com.examflow.security.Role;
import com.examflow.service.ExamService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/exams")
public class ExamController {
    private final ExamService service;

    public ExamController(ExamService service) {
        this.service = service;
    }

    @GetMapping
    @RequireRole({Role.ADMIN, Role.TEACHER})
    @Operation(summary = "教师或管理员分页查询考试")
    public ApiResponse<PageResult<ExamView>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(service.list(keyword, status, page, size));
    }

    @GetMapping("/{id}")
    @RequireRole({Role.ADMIN, Role.TEACHER})
    @Operation(summary = "查看考试管理与统计详情")
    public ApiResponse<ExamView> get(@PathVariable Long id) {
        return ApiResponse.ok(service.get(id));
    }

    @PostMapping
    @RequireRole({Role.ADMIN, Role.TEACHER})
    @Operation(summary = "创建考试草稿")
    public ApiResponse<ExamView> create(@Valid @RequestBody ExamRequest request) {
        return ApiResponse.ok(service.create(request));
    }

    @PutMapping("/{id}")
    @RequireRole({Role.ADMIN, Role.TEACHER})
    @Operation(summary = "修改考试草稿")
    public ApiResponse<ExamView> update(@PathVariable Long id, @Valid @RequestBody ExamRequest request) {
        return ApiResponse.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @RequireRole({Role.ADMIN, Role.TEACHER})
    @Operation(summary = "删除考试草稿")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/publish")
    @RequireRole({Role.ADMIN, Role.TEACHER})
    @Operation(summary = "发布考试并事务性创建不可变题目快照")
    public ApiResponse<ExamView> publish(@PathVariable Long id) {
        return ApiResponse.ok(service.publish(id));
    }

    @PostMapping("/{id}/cancel")
    @RequireRole({Role.ADMIN, Role.TEACHER})
    @Operation(summary = "取消考试并按状态保护历史提交")
    public ApiResponse<ExamView> cancel(@PathVariable Long id) {
        return ApiResponse.ok(service.cancel(id));
    }

    @GetMapping("/mine")
    @RequireRole(Role.STUDENT)
    @Operation(summary = "学生查看分配给自己的考试")
    public ApiResponse<List<StudentExamView>> mine() {
        return ApiResponse.ok(service.listForStudent(true));
    }
}
