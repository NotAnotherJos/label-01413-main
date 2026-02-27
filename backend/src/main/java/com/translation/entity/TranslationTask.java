package com.translation.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 翻译任务实体
 */
@Data
@TableName("translation_task")
@Schema(description = "翻译任务实体")
public class TranslationTask implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "任务ID")
    private Long id;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "任务编号")
    private String taskNo;

    @Schema(description = "原始文件名")
    private String originalFilename;

    @Schema(description = "原始文件存储路径")
    private String originalFilePath;

    @Schema(description = "翻译后文件路径")
    private String translatedFilePath;

    @Schema(description = "生成的术语文件路径")
    private String glossaryFilePath;

    @Schema(description = "状态：0-待处理，1-处理中，2-已完成，3-失败")
    private Integer status;

    @Schema(description = "总段落数")
    private Integer totalParagraphs;

    @Schema(description = "已翻译段落数")
    private Integer translatedParagraphs;

    @Schema(description = "API翻译数量")
    private Integer apiTranslatedCount;

    @Schema(description = "术语库匹配数量")
    private Integer glossaryMatchedCount;

    @Schema(description = "错误信息")
    private String errorMessage;

    @Schema(description = "预计完成时间")
    private LocalDateTime estimatedCompletion;

    @Schema(description = "开始时间")
    private LocalDateTime startedAt;

    @Schema(description = "完成时间")
    private LocalDateTime completedAt;

    @TableLogic
    @Schema(description = "删除标记")
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /**
     * 任务状态枚举
     */
    public interface Status {
        int PENDING = 0;
        int PROCESSING = 1;
        int COMPLETED = 2;
        int FAILED = 3;
    }
}
