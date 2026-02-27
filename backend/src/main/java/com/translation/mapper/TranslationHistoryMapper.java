package com.translation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.translation.entity.TranslationHistory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 翻译历史记录Mapper接口
 */
@Mapper
public interface TranslationHistoryMapper extends BaseMapper<TranslationHistory> {
}
