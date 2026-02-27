package com.translation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.translation.entity.Glossary;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 术语库Mapper接口
 */
@Mapper
public interface GlossaryMapper extends BaseMapper<Glossary> {

    /**
     * 根据中文术语精确匹配
     */
    @Select("SELECT * FROM glossary WHERE user_id = #{userId} AND chinese_term = #{chineseTerm} AND deleted = 0 LIMIT 1")
    Glossary findByChineseTerm(@Param("userId") Long userId, @Param("chineseTerm") String chineseTerm);

    /**
     * 批量查询用户的术语库
     */
    @Select("SELECT * FROM glossary WHERE user_id = #{userId} AND deleted = 0")
    List<Glossary> findAllByUserId(@Param("userId") Long userId);
}
