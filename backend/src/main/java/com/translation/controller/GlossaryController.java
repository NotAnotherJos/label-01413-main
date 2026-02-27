package com.translation.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.translation.common.result.PageResult;
import com.translation.common.result.Result;
import com.translation.dto.request.GlossaryQueryRequest;
import com.translation.dto.request.GlossaryRequest;
import com.translation.dto.response.GlossaryResponse;
import com.translation.service.GlossaryService;
import com.translation.util.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 术语库控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/glossary")
@RequiredArgsConstructor
@Tag(name = "术语库管理", description = "术语的增删改查和导入导出")
public class GlossaryController {

    private final GlossaryService glossaryService;

    @PostMapping("/import")
    @Operation(summary = "导入术语库", description = "上传Excel文件批量导入术语，支持百万级数据")
    public Result<Integer> importGlossary(
            @Parameter(description = "术语Excel文件(.xlsx/.xls)") 
            @RequestParam("file") MultipartFile file) {
        Long userId = UserContext.getUserId();
        int count = glossaryService.importGlossary(userId, file);
        return Result.success("成功导入 " + count + " 条术语", count);
    }

    @GetMapping("/list")
    @Operation(summary = "分页查询术语", description = "支持按中文/英文/分类筛选")
    public Result<PageResult<GlossaryResponse>> listGlossary(GlossaryQueryRequest request) {
        Long userId = UserContext.getUserId();
        IPage<GlossaryResponse> page = glossaryService.listGlossary(userId, request);
        return Result.success(PageResult.of(page));
    }

    @PostMapping
    @Operation(summary = "新增术语", description = "添加单条术语")
    public Result<Void> addGlossary(@Valid @RequestBody GlossaryRequest request) {
        Long userId = UserContext.getUserId();
        glossaryService.addGlossary(userId, request);
        return Result.success();
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新术语", description = "修改术语内容")
    public Result<Void> updateGlossary(
            @Parameter(description = "术语ID") @PathVariable Long id,
            @Valid @RequestBody GlossaryRequest request) {
        Long userId = UserContext.getUserId();
        glossaryService.updateGlossary(userId, id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除术语", description = "删除单条术语")
    public Result<Void> deleteGlossary(
            @Parameter(description = "术语ID") @PathVariable Long id) {
        Long userId = UserContext.getUserId();
        glossaryService.deleteGlossary(userId, id);
        return Result.success();
    }

    @GetMapping("/export")
    @Operation(summary = "导出术语库", description = "导出当前用户的所有术语为Excel文件")
    public ResponseEntity<byte[]> exportGlossary() {
        Long userId = UserContext.getUserId();
        byte[] data = glossaryService.exportGlossary(userId);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("attachment", "glossary_export.xlsx");
        
        return ResponseEntity.ok()
                .headers(headers)
                .body(data);
    }
}
