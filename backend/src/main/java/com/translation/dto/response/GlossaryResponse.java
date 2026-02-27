package com.translation.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 术语响应
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "术语响应")
public class GlossaryResponse {

    @Schema(description = "术语ID")
    private Long id;

    @Schema(description = "中文术语")
    private String chineseTerm;

    @Schema(description = "英文术语")
    private String englishTerm;

    @Schema(description = "分类")
    private String category;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
