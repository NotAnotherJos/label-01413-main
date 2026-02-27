package com.translation.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.translation.common.exception.BusinessException;
import com.translation.common.result.ResultCode;
import com.translation.dto.response.TranslationTaskResponse;
import com.translation.entity.GeneratedGlossary;
import com.translation.entity.TranslationHistory;
import com.translation.entity.TranslationTask;
import com.translation.mapper.GeneratedGlossaryMapper;
import com.translation.mapper.TranslationHistoryMapper;
import com.translation.mapper.TranslationTaskMapper;
import com.translation.service.DeepseekService;
import com.translation.service.GlossaryService;
import com.translation.service.TranslationService;
import com.translation.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.*;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTShd;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STShd;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 翻译服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TranslationServiceImpl implements TranslationService {

    private final TranslationTaskMapper taskMapper;
    private final TranslationHistoryMapper historyMapper;
    private final GeneratedGlossaryMapper generatedGlossaryMapper;
    private final GlossaryService glossaryService;
    private final UserService userService;
    private final DeepseekService deepseekService;

    @Value("${file.upload-path}")
    private String uploadPath;

    private static final String TIMES_NEW_ROMAN = "Times New Roman";
    private static final int FONT_SIZE = 6; // 字体大小 6.0 磅
    
    // 橙色RGB值 (255, 165, 0) 转为十六进制
    private static final String ORANGE_COLOR = "FFA500";

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TranslationTaskResponse uploadFile(Long userId, MultipartFile file) {
        log.info("上传翻译文件: userId={}, filename={}", userId, file.getOriginalFilename());

        String filename = file.getOriginalFilename();
        if (filename == null || (!filename.endsWith(".docx") && !filename.endsWith(".doc"))) {
            throw new BusinessException(ResultCode.FILE_TYPE_ERROR, "仅支持Word文件(.docx/.doc)");
        }

        try {
            // 创建上传目录
            Path userDir = Paths.get(uploadPath, String.valueOf(userId));
            Files.createDirectories(userDir);

            // 生成任务编号
            String taskNo = "TASK" + IdUtil.getSnowflakeNextIdStr();

            // 保存原始文件
            String originalPath = userDir.resolve(taskNo + "_original_" + filename).toString();
            file.transferTo(Paths.get(originalPath));

            // 统计段落数
            int totalParagraphs = countParagraphs(originalPath);

            // 创建任务记录
            TranslationTask task = new TranslationTask();
            task.setUserId(userId);
            task.setTaskNo(taskNo);
            task.setOriginalFilename(filename);
            task.setOriginalFilePath(originalPath);
            task.setStatus(TranslationTask.Status.PENDING);
            task.setTotalParagraphs(totalParagraphs);
            task.setTranslatedParagraphs(0);
            task.setApiTranslatedCount(0);
            task.setGlossaryMatchedCount(0);

            taskMapper.insert(task);

            log.info("文件上传成功: taskId={}, taskNo={}", task.getId(), taskNo);

            return convertToResponse(task);

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("文件上传失败", e);
            throw new BusinessException(ResultCode.FILE_UPLOAD_ERROR, "文件上传失败: " + e.getMessage());
        }
    }

    private int countParagraphs(String filePath) throws IOException {
        try (FileInputStream fis = new FileInputStream(filePath);
             XWPFDocument document = new XWPFDocument(fis)) {
            int count = 0;
            for (XWPFParagraph para : document.getParagraphs()) {
                if (StringUtils.hasText(para.getText())) {
                    count++;
                }
            }
            // 也统计表格中的内容
            for (XWPFTable table : document.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        for (XWPFParagraph para : cell.getParagraphs()) {
                            if (StringUtils.hasText(para.getText())) {
                                count++;
                            }
                        }
                    }
                }
            }
            return count;
        }
    }

    @Override
    @Async("translationExecutor")
    public void startTranslation(Long userId, Long taskId) {
        log.info("开始翻译任务: userId={}, taskId={}", userId, taskId);

        TranslationTask task = taskMapper.selectById(taskId);
        if (task == null || !task.getUserId().equals(userId)) {
            log.error("任务不存在: taskId={}", taskId);
            return;
        }

        if (task.getStatus() == TranslationTask.Status.PROCESSING) {
            log.warn("任务正在处理中: taskId={}", taskId);
            return;
        }

        if (task.getStatus() == TranslationTask.Status.COMPLETED) {
            log.warn("任务已完成: taskId={}", taskId);
            return;
        }

        // 更新状态为处理中
        task.setStatus(TranslationTask.Status.PROCESSING);
        task.setStartedAt(LocalDateTime.now());
        taskMapper.updateById(task);

        try {
            // 获取API密钥
            String apiKey = userService.getApiKey(userId);
            boolean useApi = StringUtils.hasText(apiKey);

            // 加载术语库缓存
            Map<String, String> glossaryCache = glossaryService.loadGlossaryCache(userId);

            // 执行翻译
            doTranslation(task, apiKey, useApi, glossaryCache);

            // 更新状态为完成
            task.setStatus(TranslationTask.Status.COMPLETED);
            task.setCompletedAt(LocalDateTime.now());
            taskMapper.updateById(task);

            log.info("翻译任务完成: taskId={}", taskId);

        } catch (Exception e) {
            log.error("翻译任务失败: taskId={}", taskId, e);
            task.setStatus(TranslationTask.Status.FAILED);
            task.setErrorMessage(e.getMessage());
            task.setCompletedAt(LocalDateTime.now());
            taskMapper.updateById(task);
        }
    }

    private void doTranslation(TranslationTask task, String apiKey, boolean useApi, 
                               Map<String, String> glossaryCache) throws IOException {
        String originalPath = task.getOriginalFilePath();
        String translatedPath = originalPath.replace("_original_", "_translated_");
        String glossaryPath = originalPath.replace("_original_", "_glossary_")
                .replace(".docx", ".xlsx").replace(".doc", ".xlsx");

        List<GeneratedGlossary> generatedGlossaries = new ArrayList<>();
        int apiCount = 0;
        int glossaryCount = 0;
        int translatedCount = 0;
        long startTime = System.currentTimeMillis();

        try (FileInputStream fis = new FileInputStream(originalPath);
             XWPFDocument document = new XWPFDocument(fis)) {

            // 处理文档段落
            for (XWPFParagraph para : document.getParagraphs()) {
                String text = para.getText();
                if (!StringUtils.hasText(text)) continue;

                TranslationResult result = translateText(text, apiKey, useApi, glossaryCache);
                
                // 替换段落内容，保持格式
                replaceParagraphText(para, result.translatedText, result.isFromApi);

                // 记录生成的术语
                GeneratedGlossary gg = new GeneratedGlossary();
                gg.setTaskId(task.getId());
                gg.setChineseTerm(text);
                gg.setEnglishTerm(result.translatedText);
                gg.setSourceType(result.isFromApi ? 1 : 0);
                generatedGlossaries.add(gg);

                if (result.isFromApi) {
                    apiCount++;
                } else {
                    glossaryCount++;
                }
                translatedCount++;

                // 更新进度
                updateProgress(task, translatedCount, apiCount, glossaryCount, startTime);
            }

            // 处理表格
            for (XWPFTable table : document.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        for (XWPFParagraph para : cell.getParagraphs()) {
                            String text = para.getText();
                            if (!StringUtils.hasText(text)) continue;

                            TranslationResult result = translateText(text, apiKey, useApi, glossaryCache);
                            replaceParagraphText(para, result.translatedText, result.isFromApi);

                            GeneratedGlossary gg = new GeneratedGlossary();
                            gg.setTaskId(task.getId());
                            gg.setChineseTerm(text);
                            gg.setEnglishTerm(result.translatedText);
                            gg.setSourceType(result.isFromApi ? 1 : 0);
                            generatedGlossaries.add(gg);

                            if (result.isFromApi) {
                                apiCount++;
                            } else {
                                glossaryCount++;
                            }
                            translatedCount++;

                            updateProgress(task, translatedCount, apiCount, glossaryCount, startTime);
                        }
                    }
                }
            }

            // 保存翻译后的文档
            try (FileOutputStream fos = new FileOutputStream(translatedPath)) {
                document.write(fos);
            }
        }

        // 生成术语Excel文件
        generateGlossaryExcel(glossaryPath, generatedGlossaries);

        // 保存生成的术语到数据库
        for (GeneratedGlossary gg : generatedGlossaries) {
            generatedGlossaryMapper.insert(gg);
        }

        // 更新任务文件路径
        task.setTranslatedFilePath(translatedPath);
        task.setGlossaryFilePath(glossaryPath);
        task.setTranslatedParagraphs(translatedCount);
        task.setApiTranslatedCount(apiCount);
        task.setGlossaryMatchedCount(glossaryCount);
        taskMapper.updateById(task);
    }

    private TranslationResult translateText(String text, String apiKey, boolean useApi, 
                                           Map<String, String> glossaryCache) {
        // 优先查找术语库
        String glossaryTranslation = glossaryCache.get(text.trim());
        if (glossaryTranslation != null) {
            return new TranslationResult(glossaryTranslation, false);
        }

        // 使用API翻译
        if (useApi) {
            try {
                String translated = deepseekService.translate(apiKey, text);
                return new TranslationResult(translated, true);
            } catch (Exception e) {
                log.warn("API翻译失败，返回原文: {}", e.getMessage());
                return new TranslationResult(text, false);
            }
        }

        // 无API密钥且术语库无匹配，返回原文
        return new TranslationResult(text, false);
    }

    private void replaceParagraphText(XWPFParagraph para, String newText, boolean highlightOrange) {
        // 保存原有的段落格式
        List<XWPFRun> runs = para.getRuns();
        if (runs == null || runs.isEmpty()) {
            XWPFRun run = para.createRun();
            run.setText(newText);
            run.setFontFamily(TIMES_NEW_ROMAN);
            run.setFontSize(FONT_SIZE);
            if (highlightOrange) {
                setHighlightColor(run);
            }
            return;
        }

        // 获取第一个run的格式作为参考
        XWPFRun firstRun = runs.get(0);
        
        // 清除所有run
        for (int i = runs.size() - 1; i >= 0; i--) {
            para.removeRun(i);
        }

        // 创建新的run
        XWPFRun newRun = para.createRun();
        newRun.setText(newText);
        newRun.setFontFamily(TIMES_NEW_ROMAN);
        newRun.setFontSize(FONT_SIZE);
        
        // 保留原有格式
        if (firstRun.isBold()) newRun.setBold(true);
        if (firstRun.isItalic()) newRun.setItalic(true);
        if (firstRun.getUnderline() != UnderlinePatterns.NONE) {
            newRun.setUnderline(firstRun.getUnderline());
        }

        // API翻译的内容标记为橙色
        if (highlightOrange) {
            setHighlightColor(newRun);
        }
    }

    /**
     * 设置文字背景为橙色
     * 使用shading（底纹）来实现真正的橙色背景，而非Word标准高亮色
     */
    private void setHighlightColor(XWPFRun run) {
        CTRPr rpr = run.getCTR().isSetRPr() ? run.getCTR().getRPr() : run.getCTR().addNewRPr();
        // 移除现有的shading并创建新的
        CTShd shd = rpr.addNewShd();
        shd.setVal(STShd.CLEAR);
        shd.setFill(ORANGE_COLOR); // 设置橙色背景 (#FFA500)
    }

    private void updateProgress(TranslationTask task, int translatedCount, int apiCount, 
                               int glossaryCount, long startTime) {
        task.setTranslatedParagraphs(translatedCount);
        task.setApiTranslatedCount(apiCount);
        task.setGlossaryMatchedCount(glossaryCount);

        // 计算预计完成时间
        if (translatedCount > 0 && task.getTotalParagraphs() > 0) {
            long elapsedMs = System.currentTimeMillis() - startTime;
            double avgTimePerPara = (double) elapsedMs / translatedCount;
            int remaining = task.getTotalParagraphs() - translatedCount;
            long estimatedRemainingMs = (long) (avgTimePerPara * remaining);
            task.setEstimatedCompletion(LocalDateTime.now().plus(estimatedRemainingMs, ChronoUnit.MILLIS));
        }

        taskMapper.updateById(task);
    }

    private void generateGlossaryExcel(String path, List<GeneratedGlossary> glossaries) throws IOException {
        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream fos = new FileOutputStream(path)) {

            Sheet sheet = workbook.createSheet("中英对照术语");

            // 表头
            Row headerRow = sheet.createRow(0);
            headerRow.createCell(0).setCellValue("中文");
            headerRow.createCell(1).setCellValue("英文");
            headerRow.createCell(2).setCellValue("来源");

            // 数据
            int rowNum = 1;
            for (GeneratedGlossary gg : glossaries) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(gg.getChineseTerm());
                row.createCell(1).setCellValue(gg.getEnglishTerm());
                row.createCell(2).setCellValue(gg.getSourceType() == 1 ? "API翻译" : "术语库匹配");
            }

            // 自动调整列宽
            for (int i = 0; i < 3; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(fos);
        }
    }

    @Override
    public TranslationTaskResponse getProgress(Long userId, Long taskId) {
        TranslationTask task = taskMapper.selectById(taskId);
        if (task == null || !task.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.TASK_NOT_FOUND);
        }
        return convertToResponse(task);
    }

    @Override
    public byte[] downloadTranslatedFile(Long userId, Long taskId) {
        TranslationTask task = taskMapper.selectById(taskId);
        if (task == null || !task.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.TASK_NOT_FOUND);
        }

        if (task.getStatus() != TranslationTask.Status.COMPLETED) {
            throw new BusinessException("任务尚未完成");
        }

        if (!StringUtils.hasText(task.getTranslatedFilePath())) {
            throw new BusinessException(ResultCode.FILE_NOT_FOUND);
        }

        try {
            return Files.readAllBytes(Paths.get(task.getTranslatedFilePath()));
        } catch (IOException e) {
            log.error("读取翻译文件失败: {}", task.getTranslatedFilePath(), e);
            throw new BusinessException(ResultCode.FILE_NOT_FOUND);
        }
    }

    @Override
    public byte[] downloadGeneratedGlossary(Long userId, Long taskId) {
        TranslationTask task = taskMapper.selectById(taskId);
        if (task == null || !task.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.TASK_NOT_FOUND);
        }

        if (task.getStatus() != TranslationTask.Status.COMPLETED) {
            throw new BusinessException("任务尚未完成");
        }

        if (!StringUtils.hasText(task.getGlossaryFilePath())) {
            throw new BusinessException(ResultCode.FILE_NOT_FOUND);
        }

        try {
            return Files.readAllBytes(Paths.get(task.getGlossaryFilePath()));
        } catch (IOException e) {
            log.error("读取术语文件失败: {}", task.getGlossaryFilePath(), e);
            throw new BusinessException(ResultCode.FILE_NOT_FOUND);
        }
    }

    @Override
    public IPage<TranslationTaskResponse> listTasks(Long userId, Integer pageNum, Integer pageSize) {
        Page<TranslationTask> page = new Page<>(pageNum, pageSize);

        LambdaQueryWrapper<TranslationTask> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(TranslationTask::getUserId, userId)
                .orderByDesc(TranslationTask::getCreatedAt);

        IPage<TranslationTask> taskPage = taskMapper.selectPage(page, queryWrapper);
        return taskPage.convert(this::convertToResponse);
    }

    @Override
    public IPage<TranslationTaskResponse> getHistory(Long userId, Integer pageNum, Integer pageSize) {
        Page<TranslationTask> page = new Page<>(pageNum, pageSize);

        LambdaQueryWrapper<TranslationTask> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(TranslationTask::getUserId, userId)
                .eq(TranslationTask::getStatus, TranslationTask.Status.COMPLETED)
                .orderByDesc(TranslationTask::getCompletedAt);

        IPage<TranslationTask> taskPage = taskMapper.selectPage(page, queryWrapper);
        return taskPage.convert(this::convertToResponse);
    }

    @Override
    public TranslationTaskResponse getTaskDetail(Long userId, Long taskId) {
        return getProgress(userId, taskId);
    }

    @Override
    public String getTranslatedFilename(Long userId, Long taskId) {
        TranslationTask task = taskMapper.selectById(taskId);
        if (task == null || !task.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.TASK_NOT_FOUND);
        }
        return "translated_" + task.getOriginalFilename();
    }

    @Override
    public String getGlossaryFilename(Long userId, Long taskId) {
        TranslationTask task = taskMapper.selectById(taskId);
        if (task == null || !task.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.TASK_NOT_FOUND);
        }
        String name = task.getOriginalFilename();
        if (name.contains(".")) {
            name = name.substring(0, name.lastIndexOf("."));
        }
        return "glossary_" + name + ".xlsx";
    }

    private TranslationTaskResponse convertToResponse(TranslationTask task) {
        TranslationTaskResponse response = TranslationTaskResponse.builder()
                .id(task.getId())
                .taskNo(task.getTaskNo())
                .originalFilename(task.getOriginalFilename())
                .status(task.getStatus())
                .totalParagraphs(task.getTotalParagraphs())
                .translatedParagraphs(task.getTranslatedParagraphs())
                .apiTranslatedCount(task.getApiTranslatedCount())
                .glossaryMatchedCount(task.getGlossaryMatchedCount())
                .errorMessage(task.getErrorMessage())
                .estimatedCompletion(task.getEstimatedCompletion())
                .startedAt(task.getStartedAt())
                .completedAt(task.getCompletedAt())
                .createdAt(task.getCreatedAt())
                .build();

        // 计算预计剩余时间
        if (task.getEstimatedCompletion() != null && task.getStatus() == TranslationTask.Status.PROCESSING) {
            long seconds = ChronoUnit.SECONDS.between(LocalDateTime.now(), task.getEstimatedCompletion());
            response.setEstimatedRemainingSeconds(Math.max(0, seconds));
        }

        return response;
    }

    /**
     * 翻译结果内部类
     */
    private record TranslationResult(String translatedText, boolean isFromApi) {}
}
