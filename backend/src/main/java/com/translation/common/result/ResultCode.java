package com.translation.common.result;

import lombok.Getter;

/**
 * 响应状态码枚举
 */
@Getter
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    FAIL(500, "操作失败"),
    
    // 参数错误 4xx
    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "未授权，请先登录"),
    FORBIDDEN(403, "权限不足"),
    NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "请求方法不允许"),
    
    // 业务错误 5xx
    USER_NOT_EXIST(5001, "用户不存在"),
    USER_ALREADY_EXIST(5002, "用户名已存在"),
    PASSWORD_ERROR(5003, "密码错误"),
    TOKEN_INVALID(5004, "Token无效或已过期"),
    
    FILE_UPLOAD_ERROR(5101, "文件上传失败"),
    FILE_NOT_FOUND(5102, "文件不存在"),
    FILE_TYPE_ERROR(5103, "文件类型不支持"),
    
    TASK_NOT_FOUND(5201, "翻译任务不存在"),
    TASK_PROCESSING(5202, "任务正在处理中"),
    TASK_ALREADY_COMPLETED(5203, "任务已完成"),
    
    GLOSSARY_IMPORT_ERROR(5301, "术语库导入失败"),
    GLOSSARY_NOT_FOUND(5302, "术语不存在"),
    
    API_KEY_NOT_SET(5401, "未设置API密钥"),
    API_CALL_ERROR(5402, "API调用失败"),
    
    SYSTEM_ERROR(9999, "系统异常，请稍后重试");

    private final Integer code;
    private final String message;

    ResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
