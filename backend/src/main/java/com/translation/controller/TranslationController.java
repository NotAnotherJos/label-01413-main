package com.translation.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.translation.common.result.PageResult;
import com.translation.common.result.Result;
import com.translation.dto.response.TranslationTaskResponse;
import com.translation.service.TranslationService;
import com.translation.util.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 翻译任务控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/translation")
@RequiredArgsConstructor
@Tag(name = "翻译任务", description = "Word文件翻译任务管理")
public class TranslationController {

    private final TranslationService translationService;

    @PostMapping("/upload")
    @Operation(summary = "上传待翻译文件", description = "上传Word文件(.docx/.doc)创建翻译任务")
    public Result<TranslationTaskResponse> uploadFile(
            @Parameter(description = "Word文件") 
            @RequestParam("file") MultipartFile file) {
        Long userId = UserContext.getUserId();
        TranslationTaskResponse response = translationService.uploadFile(userId, file);
        return Result.success(response);
    }

    @PostMapping("/{taskId}/start")
    @Operation(summary = "开始翻译", description = "启动翻译任务，异步执行")
    public Result<Void> startTranslation(
            @Parameter(description = "任务ID") @PathVariable Long taskId) {
        Long userId = UserContext.getUserId();
        translationService.startTranslation(userId, taskId);
        return Result.successMessage("翻译任务已启动");
    }

    @GetMapping("/{taskId}/progress")
    @Operation(summary = "获取翻译进度", description = "查询翻译任务的实时进度和预计完成时间")
    public Result<TranslationTaskResponse> getProgress(
            @Parameter(description = "任务ID") @PathVariable Long taskId) {
        Long userId = UserContext.getUserId();
        TranslationTaskResponse response = translationService.getProgress(userId, taskId);
        return Result.success(response);
    }

    @GetMapping("/{taskId}/detail")
    @Operation(summary = "获取任务详情", description = "查询翻译任务的详细信息")
    public Result<TranslationTaskResponse> getTaskDetail(
            @Parameter(description = "任务ID") @PathVariable Long taskId) {
        Long userId = UserContext.getUserId();
        TranslationTaskResponse response = translationService.getTaskDetail(userId, taskId);
        return Result.success(response);
    }

    @GetMapping("/{taskId}/download")
    @Operation(summary = "下载翻译文件", description = "下载翻译完成后的Word文件")
    public ResponseEntity<byte[]> downloadTranslatedFile(
            @Parameter(description = "任务ID") @PathVariable Long taskId) {
        Long userId = UserContext.getUserId();
        byte[] data = translationService.downloadTranslatedFile(userId, taskId);
        String filename = translationService.getTranslatedFilename(userId, taskId);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, 
                "attachment; filename=\"" + URLEncoder.encode(filename, StandardCharsets.UTF_8) + "\"");
        
        return ResponseEntity.ok()
                .headers(headers)
                .body(data);
    }

    @GetMapping("/{taskId}/glossary")
    @Operation(summary = "下载术语文件", description = "下载本次翻译生成的中英对照术语Excel")
    public ResponseEntity<byte[]> downloadGlossary(
            @Parameter(description = "任务ID") @PathVariable Long taskId) {
        Long userId = UserContext.getUserId();
        byte[] data = translationService.downloadGeneratedGlossary(userId, taskId);
        String filename = translationService.getGlossaryFilename(userId, taskId);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, 
                "attachment; filename=\"" + URLEncoder.encode(filename, StandardCharsets.UTF_8) + "\"");
        
        return ResponseEntity.ok()
                .headers(headers)
                .body(data);
    }

    @GetMapping("/list")
    @Operation(summary = "获取任务列表", description = "分页查询当前用户的所有翻译任务")
    public Result<PageResult<TranslationTaskResponse>> listTasks(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") Integer pageSize) {
        Long userId = UserContext.getUserId();
        IPage<TranslationTaskResponse> page = translationService.listTasks(userId, pageNum, pageSize);
        return Result.success(PageResult.of(page));
    }

    @GetMapping("/history")
    @Operation(summary = "获取翻译历史", description = "分页查询已完成的翻译任务历史记录")
    public Result<PageResult<TranslationTaskResponse>> getHistory(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") Integer pageSize) {
        Long userId = UserContext.getUserId();
        IPage<TranslationTaskResponse> page = translationService.getHistory(userId, pageNum, pageSize);
        return Result.success(PageResult.of(page));
    }
}
