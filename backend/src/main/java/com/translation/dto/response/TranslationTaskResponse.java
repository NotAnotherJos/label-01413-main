package com.translation.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 翻译任务响应
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "翻译任务响应")
public class TranslationTaskResponse {

    @Schema(description = "任务ID")
    private Long id;

    @Schema(description = "任务编号")
    private String taskNo;

    @Schema(description = "原始文件名")
    private String originalFilename;

    @Schema(description = "状态：0-待处理，1-处理中，2-已完成，3-失败")
    private Integer status;

    @Schema(description = "状态描述")
    private String statusDesc;

    @Schema(description = "总段落数")
    private Integer totalParagraphs;

    @Schema(description = "已翻译段落数")
    private Integer translatedParagraphs;

    @Schema(description = "API翻译数量")
    private Integer apiTranslatedCount;

    @Schema(description = "术语库匹配数量")
    private Integer glossaryMatchedCount;

    @Schema(description = "翻译进度（百分比）")
    private Double progress;

    @Schema(description = "预计完成时间")
    private LocalDateTime estimatedCompletion;

    @Schema(description = "预计剩余时间（秒）")
    private Long estimatedRemainingSeconds;

    @Schema(description = "错误信息")
    private String errorMessage;

    @Schema(description = "开始时间")
    private LocalDateTime startedAt;

    @Schema(description = "完成时间")
    private LocalDateTime completedAt;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 获取状态描述
     */
    public String getStatusDesc() {
        if (status == null) return "未知";
        return switch (status) {
            case 0 -> "待处理";
            case 1 -> "处理中";
            case 2 -> "已完成";
            case 3 -> "失败";
            default -> "未知";
        };
    }

    /**
     * 计算翻译进度
     */
    public Double getProgress() {
        if (totalParagraphs == null || totalParagraphs == 0) {
            return 0.0;
        }
        if (translatedParagraphs == null) {
            return 0.0;
        }
        return Math.round(translatedParagraphs * 10000.0 / totalParagraphs) / 100.0;
    }
}
