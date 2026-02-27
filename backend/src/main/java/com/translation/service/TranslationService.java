package com.translation.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.translation.dto.response.TranslationTaskResponse;
import org.springframework.web.multipart.MultipartFile;

/**
 * 翻译服务接口
 */
public interface TranslationService {

    /**
     * 上传待翻译的Word文件
     */
    TranslationTaskResponse uploadFile(Long userId, MultipartFile file);

    /**
     * 开始翻译任务
     */
    void startTranslation(Long userId, Long taskId);

    /**
     * 获取翻译进度
     */
    TranslationTaskResponse getProgress(Long userId, Long taskId);

    /**
     * 下载翻译后的文件
     */
    byte[] downloadTranslatedFile(Long userId, Long taskId);

    /**
     * 下载生成的术语文件
     */
    byte[] downloadGeneratedGlossary(Long userId, Long taskId);

    /**
     * 获取翻译任务列表
     */
    IPage<TranslationTaskResponse> listTasks(Long userId, Integer pageNum, Integer pageSize);

    /**
     * 获取翻译历史记录
     */
    IPage<TranslationTaskResponse> getHistory(Long userId, Integer pageNum, Integer pageSize);

    /**
     * 获取任务详情
     */
    TranslationTaskResponse getTaskDetail(Long userId, Long taskId);

    /**
     * 获取翻译后文件的文件名
     */
    String getTranslatedFilename(Long userId, Long taskId);

    /**
     * 获取术语文件的文件名
     */
    String getGlossaryFilename(Long userId, Long taskId);
}
