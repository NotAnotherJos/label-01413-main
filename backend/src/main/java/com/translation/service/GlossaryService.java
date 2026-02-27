package com.translation.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.translation.dto.request.GlossaryQueryRequest;
import com.translation.dto.request.GlossaryRequest;
import com.translation.dto.response.GlossaryResponse;
import com.translation.entity.Glossary;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 术语库服务接口
 */
public interface GlossaryService {

    /**
     * 导入术语Excel文件
     */
    int importGlossary(Long userId, MultipartFile file);

    /**
     * 分页查询术语
     */
    IPage<GlossaryResponse> listGlossary(Long userId, GlossaryQueryRequest request);

    /**
     * 新增术语
     */
    void addGlossary(Long userId, GlossaryRequest request);

    /**
     * 更新术语
     */
    void updateGlossary(Long userId, Long glossaryId, GlossaryRequest request);

    /**
     * 删除术语
     */
    void deleteGlossary(Long userId, Long glossaryId);

    /**
     * 导出术语Excel
     */
    byte[] exportGlossary(Long userId);

    /**
     * 根据中文术语精确匹配
     */
    Glossary findByChineseTerm(Long userId, String chineseTerm);

    /**
     * 加载用户术语库到内存缓存
     */
    Map<String, String> loadGlossaryCache(Long userId);

    /**
     * 批量查询术语
     */
    List<Glossary> findAllByUserId(Long userId);
}
