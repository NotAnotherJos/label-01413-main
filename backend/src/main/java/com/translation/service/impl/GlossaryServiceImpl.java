package com.translation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.translation.common.exception.BusinessException;
import com.translation.common.result.ResultCode;
import com.translation.dto.request.GlossaryQueryRequest;
import com.translation.dto.request.GlossaryRequest;
import com.translation.dto.response.GlossaryResponse;
import com.translation.entity.Glossary;
import com.translation.mapper.GlossaryMapper;
import com.translation.service.GlossaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 术语库服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GlossaryServiceImpl implements GlossaryService {

    private final GlossaryMapper glossaryMapper;
    
    // 用户术语库缓存 userId -> (chineseTerm -> englishTerm)
    private final Map<Long, Map<String, String>> glossaryCache = new ConcurrentHashMap<>();

    private static final int BATCH_SIZE = 1000;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importGlossary(Long userId, MultipartFile file) {
        log.info("开始导入术语库: userId={}, filename={}", userId, file.getOriginalFilename());

        String filename = file.getOriginalFilename();
        if (filename == null || (!filename.endsWith(".xlsx") && !filename.endsWith(".xls"))) {
            throw new BusinessException(ResultCode.FILE_TYPE_ERROR, "仅支持Excel文件(.xlsx/.xls)");
        }

        int importCount = 0;
        List<Glossary> batchList = new ArrayList<>();

        try (InputStream is = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(is)) {

            Sheet sheet = workbook.getSheetAt(0);
            int lastRowNum = sheet.getLastRowNum();

            for (int i = 1; i <= lastRowNum; i++) { // 跳过表头
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String chineseTerm = getCellStringValue(row.getCell(0));
                String englishTerm = getCellStringValue(row.getCell(1));

                if (!StringUtils.hasText(chineseTerm) || !StringUtils.hasText(englishTerm)) {
                    continue;
                }

                Glossary glossary = new Glossary();
                glossary.setUserId(userId);
                glossary.setChineseTerm(chineseTerm.trim());
                glossary.setEnglishTerm(englishTerm.trim());
                
                // 如果有第三列，作为分类
                if (row.getLastCellNum() > 2) {
                    String category = getCellStringValue(row.getCell(2));
                    glossary.setCategory(category);
                }

                batchList.add(glossary);

                // 批量插入
                if (batchList.size() >= BATCH_SIZE) {
                    saveBatch(batchList);
                    importCount += batchList.size();
                    batchList.clear();
                    log.debug("已导入 {} 条术语", importCount);
                }
            }

            // 处理剩余数据
            if (!batchList.isEmpty()) {
                saveBatch(batchList);
                importCount += batchList.size();
            }

            // 清除缓存
            glossaryCache.remove(userId);

            log.info("术语库导入完成: userId={}, importCount={}", userId, importCount);
            return importCount;

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("术语库导入失败: userId={}", userId, e);
            throw new BusinessException(ResultCode.GLOSSARY_IMPORT_ERROR, "导入失败: " + e.getMessage());
        }
    }

    private void saveBatch(List<Glossary> list) {
        for (Glossary glossary : list) {
            // 先检查是否存在相同的术语
            LambdaQueryWrapper<Glossary> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(Glossary::getUserId, glossary.getUserId())
                    .eq(Glossary::getChineseTerm, glossary.getChineseTerm());
            Glossary existing = glossaryMapper.selectOne(queryWrapper);
            
            if (existing != null) {
                // 更新已存在的术语
                existing.setEnglishTerm(glossary.getEnglishTerm());
                existing.setCategory(glossary.getCategory());
                glossaryMapper.updateById(existing);
            } else {
                // 插入新术语
                glossaryMapper.insert(glossary);
            }
        }
    }

    private String getCellStringValue(Cell cell) {
        if (cell == null) return null;
        
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
    }

    @Override
    public IPage<GlossaryResponse> listGlossary(Long userId, GlossaryQueryRequest request) {
        Page<Glossary> page = new Page<>(request.getPageNum(), request.getPageSize());
        
        LambdaQueryWrapper<Glossary> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Glossary::getUserId, userId);
        
        if (StringUtils.hasText(request.getChineseTerm())) {
            queryWrapper.like(Glossary::getChineseTerm, request.getChineseTerm());
        }
        if (StringUtils.hasText(request.getEnglishTerm())) {
            queryWrapper.like(Glossary::getEnglishTerm, request.getEnglishTerm());
        }
        if (StringUtils.hasText(request.getCategory())) {
            queryWrapper.eq(Glossary::getCategory, request.getCategory());
        }
        
        queryWrapper.orderByDesc(Glossary::getCreatedAt);
        
        IPage<Glossary> glossaryPage = glossaryMapper.selectPage(page, queryWrapper);
        
        return glossaryPage.convert(this::convertToResponse);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addGlossary(Long userId, GlossaryRequest request) {
        log.info("新增术语: userId={}, chineseTerm={}", userId, request.getChineseTerm());
        
        // 检查是否已存在
        LambdaQueryWrapper<Glossary> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Glossary::getUserId, userId)
                .eq(Glossary::getChineseTerm, request.getChineseTerm());
        if (glossaryMapper.selectCount(queryWrapper) > 0) {
            throw new BusinessException("该术语已存在");
        }
        
        Glossary glossary = new Glossary();
        glossary.setUserId(userId);
        glossary.setChineseTerm(request.getChineseTerm());
        glossary.setEnglishTerm(request.getEnglishTerm());
        glossary.setCategory(request.getCategory());
        
        glossaryMapper.insert(glossary);
        
        // 清除缓存
        glossaryCache.remove(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateGlossary(Long userId, Long glossaryId, GlossaryRequest request) {
        log.info("更新术语: userId={}, glossaryId={}", userId, glossaryId);
        
        Glossary glossary = glossaryMapper.selectById(glossaryId);
        if (glossary == null || !glossary.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.GLOSSARY_NOT_FOUND);
        }
        
        glossary.setChineseTerm(request.getChineseTerm());
        glossary.setEnglishTerm(request.getEnglishTerm());
        glossary.setCategory(request.getCategory());
        
        glossaryMapper.updateById(glossary);
        
        // 清除缓存
        glossaryCache.remove(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteGlossary(Long userId, Long glossaryId) {
        log.info("删除术语: userId={}, glossaryId={}", userId, glossaryId);
        
        Glossary glossary = glossaryMapper.selectById(glossaryId);
        if (glossary == null || !glossary.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.GLOSSARY_NOT_FOUND);
        }
        
        glossaryMapper.deleteById(glossaryId);
        
        // 清除缓存
        glossaryCache.remove(userId);
    }

    @Override
    public byte[] exportGlossary(Long userId) {
        log.info("导出术语库: userId={}", userId);
        
        List<Glossary> glossaryList = glossaryMapper.findAllByUserId(userId);
        
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            
            Sheet sheet = workbook.createSheet("术语库");
            
            // 创建表头
            Row headerRow = sheet.createRow(0);
            headerRow.createCell(0).setCellValue("中文术语");
            headerRow.createCell(1).setCellValue("英文术语");
            headerRow.createCell(2).setCellValue("分类");
            
            // 填充数据
            int rowNum = 1;
            for (Glossary glossary : glossaryList) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(glossary.getChineseTerm());
                row.createCell(1).setCellValue(glossary.getEnglishTerm());
                row.createCell(2).setCellValue(glossary.getCategory() != null ? glossary.getCategory() : "");
            }
            
            // 自动调整列宽
            for (int i = 0; i < 3; i++) {
                sheet.autoSizeColumn(i);
            }
            
            workbook.write(out);
            return out.toByteArray();
            
        } catch (Exception e) {
            log.error("导出术语库失败: userId={}", userId, e);
            throw new BusinessException("导出失败: " + e.getMessage());
        }
    }

    @Override
    public Glossary findByChineseTerm(Long userId, String chineseTerm) {
        return glossaryMapper.findByChineseTerm(userId, chineseTerm);
    }

    @Override
    public Map<String, String> loadGlossaryCache(Long userId) {
        return glossaryCache.computeIfAbsent(userId, id -> {
            log.info("加载用户术语库缓存: userId={}", id);
            List<Glossary> list = glossaryMapper.findAllByUserId(id);
            Map<String, String> cache = new HashMap<>(list.size());
            for (Glossary g : list) {
                cache.put(g.getChineseTerm(), g.getEnglishTerm());
            }
            log.info("术语库缓存加载完成: userId={}, size={}", id, cache.size());
            return cache;
        });
    }

    @Override
    public List<Glossary> findAllByUserId(Long userId) {
        return glossaryMapper.findAllByUserId(userId);
    }

    private GlossaryResponse convertToResponse(Glossary glossary) {
        return GlossaryResponse.builder()
                .id(glossary.getId())
                .chineseTerm(glossary.getChineseTerm())
                .englishTerm(glossary.getEnglishTerm())
                .category(glossary.getCategory())
                .createdAt(glossary.getCreatedAt())
                .build();
    }
}
