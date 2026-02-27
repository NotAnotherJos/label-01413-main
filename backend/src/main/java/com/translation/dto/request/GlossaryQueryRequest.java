package com.translation.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 术语查询请求
 */
@Data
@Schema(description = "术语查询请求")
public class GlossaryQueryRequest {

    @Schema(description = "中文术语（模糊查询）")
    private String chineseTerm;

    @Schema(description = "英文术语（模糊查询）")
    private String englishTerm;

    @Schema(description = "分类")
    private String category;

    @Schema(description = "页码", example = "1")
    private Integer pageNum = 1;

    @Schema(description = "每页条数", example = "10")
    private Integer pageSize = 10;
}
