package com.examflow.controller;

import com.examflow.common.ApiResponse;
import com.examflow.common.PageResult;
import com.examflow.dto.PaperDtos.PaperRequest;
import com.examflow.dto.PaperDtos.PaperView;
import com.examflow.dto.PaperDtos.RandomPaperRequest;
import com.examflow.security.RequireRole;
import com.examflow.security.Role;
import com.examflow.service.PaperService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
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
@RequestMapping("/api/papers")
@RequireRole({Role.ADMIN, Role.TEACHER})
public class PaperController {
    private final PaperService service;

    public PaperController(PaperService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "分页查询试卷")
    public ApiResponse<PageResult<PaperView>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(service.list(keyword, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查看试卷详情")
    public ApiResponse<PaperView> get(@PathVariable Long id) {
        return ApiResponse.ok(service.get(id));
    }

    @PostMapping
    @Operation(summary = "手动组卷")
    public ApiResponse<PaperView> create(@Valid @RequestBody PaperRequest request) {
        return ApiResponse.ok(service.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "修改试卷")
    public ApiResponse<PaperView> update(@PathVariable Long id, @Valid @RequestBody PaperRequest request) {
        return ApiResponse.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除未被考试引用的试卷")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/random")
    @Operation(summary = "随机组卷（整体成功或失败）")
    public ApiResponse<PaperView> random(@Valid @RequestBody RandomPaperRequest request) {
        return ApiResponse.ok(service.createRandom(request));
    }
}
