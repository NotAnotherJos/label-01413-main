package com.translation.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 术语请求
 */
@Data
@Schema(description = "术语请求")
public class GlossaryRequest {

    @NotBlank(message = "中文术语不能为空")
    @Schema(description = "中文术语", example = "人工智能", requiredMode = Schema.RequiredMode.REQUIRED)
    private String chineseTerm;

    @NotBlank(message = "英文术语不能为空")
    @Schema(description = "英文术语", example = "Artificial Intelligence", requiredMode = Schema.RequiredMode.REQUIRED)
    private String englishTerm;

    @Schema(description = "分类", example = "技术")
    private String category;
}
