package com.translation.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * API密钥更新请求
 */
@Data
@Schema(description = "API密钥更新请求")
public class ApiKeyRequest {

    @NotBlank(message = "API密钥不能为空")
    @Schema(description = "Deepseek API密钥", requiredMode = Schema.RequiredMode.REQUIRED)
    private String apiKey;
}
