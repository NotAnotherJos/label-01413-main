package com.translation.aspect;

import cn.hutool.json.JSONUtil;
import com.translation.entity.OperationLog;
import com.translation.mapper.OperationLogMapper;
import com.translation.util.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * 操作日志切面
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private final OperationLogMapper operationLogMapper;

    @Pointcut("execution(* com.translation.controller..*.*(..))")
    public void controllerPointcut() {}

    @Around("controllerPointcut()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        
        OperationLog operationLog = new OperationLog();
        operationLog.setUserId(UserContext.getUserId());
        operationLog.setUsername(UserContext.getUsername());
        
        // 获取请求信息
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            operationLog.setRequestUrl(request.getRequestURI());
            operationLog.setMethod(request.getMethod());
            operationLog.setIpAddress(getClientIp(request));
        }
        
        // 获取类名和方法名
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = signature.getName();
        operationLog.setModule(className.replace("Controller", ""));
        operationLog.setOperation(methodName);
        
        // 获取参数
        try {
            String params = getParams(joinPoint, signature);
            operationLog.setRequestParams(params);
        } catch (Exception e) {
            log.warn("获取请求参数失败", e);
        }
        
        Object result = null;
        try {
            result = joinPoint.proceed();
            operationLog.setStatus(1);
            
            // 记录响应结果（限制长度）
            try {
                String resultJson = JSONUtil.toJsonStr(result);
                if (resultJson.length() > 2000) {
                    resultJson = resultJson.substring(0, 2000) + "...";
                }
                operationLog.setResponseResult(resultJson);
            } catch (Exception e) {
                log.warn("序列化响应结果失败", e);
            }
            
            return result;
        } catch (Throwable e) {
            operationLog.setStatus(0);
            operationLog.setErrorMsg(e.getMessage());
            throw e;
        } finally {
            long executionTime = System.currentTimeMillis() - startTime;
            operationLog.setExecutionTime(executionTime);
            
            // 异步保存日志
            try {
                operationLogMapper.insert(operationLog);
            } catch (Exception e) {
                log.error("保存操作日志失败", e);
            }
            
            log.info("请求完成: {} {} - {}ms", 
                    operationLog.getMethod(), 
                    operationLog.getRequestUrl(), 
                    executionTime);
        }
    }
    
    private String getParams(ProceedingJoinPoint joinPoint, MethodSignature signature) {
        String[] paramNames = signature.getParameterNames();
        Object[] args = joinPoint.getArgs();
        
        if (paramNames == null || args == null) {
            return "{}";
        }
        
        Map<String, Object> params = new HashMap<>();
        for (int i = 0; i < paramNames.length; i++) {
            Object arg = args[i];
            if (arg instanceof MultipartFile) {
                MultipartFile file = (MultipartFile) arg;
                params.put(paramNames[i], "File: " + file.getOriginalFilename());
            } else if (arg != null && !arg.getClass().getName().startsWith("jakarta.servlet")) {
                params.put(paramNames[i], arg);
            }
        }
        
        String json = JSONUtil.toJsonStr(params);
        if (json.length() > 2000) {
            json = json.substring(0, 2000) + "...";
        }
        return json;
    }
    
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 多个代理时，第一个IP为真实IP
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
