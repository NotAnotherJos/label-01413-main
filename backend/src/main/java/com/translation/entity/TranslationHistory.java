package com.translation.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 翻译历史记录实体
 */
@Data
@TableName("translation_history")
@Schema(description = "翻译历史记录实体")
public class TranslationHistory implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "记录ID")
    private Long id;

    @Schema(description = "任务ID")
    private Long taskId;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "原文")
    private String originalText;

    @Schema(description = "译文")
    private String translatedText;

    @Schema(description = "翻译来源：0-术语库匹配，1-API翻译")
    private Integer translationSource;

    @Schema(description = "段落索引")
    private Integer paragraphIndex;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 翻译来源枚举
     */
    public interface Source {
        int GLOSSARY = 0;
        int API = 1;
    }
}
