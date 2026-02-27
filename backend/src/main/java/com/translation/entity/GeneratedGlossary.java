package com.translation.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 生成的术语实体
 */
@Data
@TableName("generated_glossary")
@Schema(description = "生成的术语实体")
public class GeneratedGlossary implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id;

    @Schema(description = "任务ID")
    private Long taskId;

    @Schema(description = "中文术语")
    private String chineseTerm;

    @Schema(description = "英文术语")
    private String englishTerm;

    @Schema(description = "来源类型：0-术语库匹配，1-API翻译")
    private Integer sourceType;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
