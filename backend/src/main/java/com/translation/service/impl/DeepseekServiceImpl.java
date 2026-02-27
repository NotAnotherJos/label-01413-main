package com.translation.service.impl;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.translation.common.exception.BusinessException;
import com.translation.common.result.ResultCode;
import com.translation.service.DeepseekService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Deepseek API服务实现
 */
@Slf4j
@Service
public class DeepseekServiceImpl implements DeepseekService {

    @Value("${deepseek.api-url}")
    private String apiUrl;

    @Value("${deepseek.model}")
    private String model;

    @Value("${deepseek.max-tokens}")
    private Integer maxTokens;

    @Value("${deepseek.timeout}")
    private Integer timeout;

    private static final String TRANSLATION_PROMPT = """
            你是一个专业的中英翻译专家。请将以下中文文本翻译成英文。
            要求：
            1. 翻译要准确、专业、流畅
            2. 保持原文的语气和风格
            3. 只返回翻译结果，不要添加任何解释或额外内容
            
            中文原文：
            %s
            """;

    @Override
    public String translate(String apiKey, String text) {
        log.debug("调用Deepseek API翻译: textLength={}", text.length());

        try {
            // 构建请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("max_tokens", maxTokens);
            requestBody.put("temperature", 0.3);

            List<Map<String, String>> messages = new ArrayList<>();
            Map<String, String> userMessage = new HashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", String.format(TRANSLATION_PROMPT, text));
            messages.add(userMessage);
            requestBody.put("messages", messages);

            String jsonBody = JSONUtil.toJsonStr(requestBody);

            // 发送请求
            HttpResponse response = HttpRequest.post(apiUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(jsonBody)
                    .timeout(timeout)
                    .execute();

            if (!response.isOk()) {
                log.error("Deepseek API调用失败: status={}, body={}", 
                        response.getStatus(), response.body());
                throw new BusinessException(ResultCode.API_CALL_ERROR, 
                        "API调用失败: " + response.getStatus());
            }

            // 解析响应
            JSONObject jsonResponse = JSONUtil.parseObj(response.body());
            
            if (jsonResponse.containsKey("error")) {
                String errorMsg = jsonResponse.getJSONObject("error").getStr("message");
                log.error("Deepseek API返回错误: {}", errorMsg);
                throw new BusinessException(ResultCode.API_CALL_ERROR, "API错误: " + errorMsg);
            }

            String translatedText = jsonResponse
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getStr("content");

            log.debug("Deepseek翻译完成: resultLength={}", translatedText.length());
            return translatedText.trim();

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Deepseek API调用异常", e);
            throw new BusinessException(ResultCode.API_CALL_ERROR, 
                    "API调用异常: " + e.getMessage());
        }
    }

    @Override
    public boolean validateApiKey(String apiKey) {
        try {
            // 简单测试API密钥
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("max_tokens", 10);

            List<Map<String, String>> messages = new ArrayList<>();
            Map<String, String> userMessage = new HashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", "Hello");
            messages.add(userMessage);
            requestBody.put("messages", messages);

            HttpResponse response = HttpRequest.post(apiUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(JSONUtil.toJsonStr(requestBody))
                    .timeout(10000)
                    .execute();

            return response.isOk();
        } catch (Exception e) {
            log.warn("API密钥验证失败: {}", e.getMessage());
            return false;
        }
    }
}
