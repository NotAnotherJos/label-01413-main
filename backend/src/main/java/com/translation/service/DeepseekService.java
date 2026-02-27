package com.translation.service;

/**
 * Deepseek API服务接口
 */
public interface DeepseekService {

    /**
     * 调用Deepseek API进行翻译
     * @param apiKey API密钥
     * @param text 待翻译文本
     * @return 翻译结果
     */
    String translate(String apiKey, String text);

    /**
     * 检查API密钥是否有效
     */
    boolean validateApiKey(String apiKey);
}
