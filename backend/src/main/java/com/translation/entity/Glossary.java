package com.translation.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 术语库实体
 */
@Data
@TableName("glossary")
@Schema(description = "术语库实体")
public class Glossary implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "术语ID")
    private Long id;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "中文术语")
    private String chineseTerm;

    @Schema(description = "英文术语")
    private String englishTerm;

    @Schema(description = "分类")
    private String category;

    @TableLogic
    @Schema(description = "删除标记")
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
