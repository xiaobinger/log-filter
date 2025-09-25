package com.logfilter.bean;

import ch.qos.logback.classic.pattern.ClassicConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import com.logfilter.properties.LogFilterProperties;
import com.logfilter.utils.LogFilterUtils;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

/**
 * @author xiongbing
 * @date 2025/9/5 10:25
 * @description 自定义Logback转换器，用于过滤日志中的敏感数据
 */
@Slf4j
@SuppressWarnings("unused")
public class SensitiveDataConverter extends ClassicConverter {
    // 配置属性
    private static LogFilterProperties properties = new LogFilterProperties();
    /**
     * 设置配置属性
     */
    public static void setProperties(LogFilterProperties properties) {
        SensitiveDataConverter.properties = properties;
    }

    @Override
    public String convert(ILoggingEvent event) {
        String formattedMessage = event.getFormattedMessage();

        if (formattedMessage == null || formattedMessage.isEmpty()) {
            return formattedMessage;
        }
        // 检查是否启用过滤
        if (properties == null || !properties.isEnabled()) {
            return formattedMessage;
        }
        try {
            // 检查是否是JSON格式的消息
            if (isJsonMessage(formattedMessage)) {
                // 处理JSON消息 -- 敏感字段
                return processJsonMessage(formattedMessage);
            }
            // 如果参数是Map/Object toString格式
            else if (isMapLikeFormat(formattedMessage)) {
                return processMapLikeMessage(formattedMessage);
            }
            // 获取原始消息模式（如 "xxxxx:{}"）
            String messagePattern = event.getMessage();
            // 获取参数数组
            Object[] argumentArray = event.getArgumentArray();
            // 处理普通消息（包括带参数的消息） - 应用正则表达式过滤
            return processRegularMessage(formattedMessage, messagePattern, argumentArray);
        } catch (Exception e) {
            // 如果处理失败，返回原始消息
            return formattedMessage;
        }
    }

    /**
     * 处理JSON消息
     */
    private String processJsonMessage(String message) {
        String result = message;

        // 处理敏感字段
        List<String> sensitiveKeys = properties.getSensitiveKeys();
        if (!sensitiveKeys.isEmpty()) {
            System.out.println("====>SensitiveKeys: " + sensitiveKeys);
            result = LogFilterUtils.extractParamsForLog(result, properties.getReplacement(), sensitiveKeys::contains);
        }

        // 处理替换关键词
        String[] replaceKeys = getReplaceKeys();
        if (replaceKeys.length > 0) {
            result = LogFilterUtils.extractParamsForLog(result, properties.getReplacement(), replaceKeys);
        }

        return result;
    }

    /**
     * 处理普通消息（包括带参数的消息）
     */
    private String processRegularMessage(String formattedMessage, String messagePattern, Object[] argumentArray) {
        String result = formattedMessage;

        // 如果有参数数组，尝试分析参数中的敏感数据
        if (argumentArray != null && argumentArray.length > 0) {
            result = processMessageWithArguments(formattedMessage, messagePattern, argumentArray);
        }

        // 应用正则表达式过滤
        result = filterByPatterns(result);

        return result;
    }

    /**
     * 处理带参数的消息
     */
    private String processMessageWithArguments(String formattedMessage, String messagePattern, Object[] argumentArray) {
        String result = formattedMessage;

        // 遍历所有参数，检查是否包含敏感数据
        for (Object arg : argumentArray) {
            if (arg != null) {
                String argStr = arg.toString();

                // 如果参数是JSON格式，处理JSON中的敏感字段
                if (isJsonMessage(argStr)) {
                    String filteredJson = processJsonMessage(argStr);
                    // 替换原消息中的JSON部分
                    result = result.replace(argStr, filteredJson);
                }
                // 如果参数是Map/Object toString格式
                else if (isMapLikeFormat(argStr)) {
                    String filteredMap = processMapLikeMessage(argStr);
                    result = result.replace(argStr, filteredMap);
                }
                // 如果参数包含敏感关键词，进行替换
                else {
                    result = filterSensitiveArguments(result, argStr);
                }
            }
        }

        return result;
    }


    /**
     * 判断是否为Map或Object的toString格式
     */
    private boolean isMapLikeFormat(String message) {
        if (message == null || message.isEmpty()) {
            return false;
        }
        String trimmed = message.trim();
        boolean includeParentheses = trimmed.startsWith("{") && trimmed.endsWith("}");
        boolean includeColon = trimmed.contains(":");
        boolean includeEquals = trimmed.contains("=");
        if (!includeParentheses || !includeEquals) {
            return false;
        }
        return !includeColon || trimmed.indexOf(":") > trimmed.indexOf("=");
    }

    /**
     * 处理Map/Object toString格式的消息
     */
    private String processMapLikeMessage(String message) {
        if (!isMapLikeFormat(message)) {
            return message;
        }

        String result = message;
        String replacement = properties.getReplacement();

        // 获取敏感关键词列表
        List<String> sensitiveKeys = new ArrayList<>();
        sensitiveKeys.addAll(properties.getSensitiveKeys());
        sensitiveKeys.addAll(properties.getReplaceKeys());

        // 解析 {a=b,c=d} 格式
        // 移除大括号
        String content = message.trim().substring(1, message.trim().length() - 1);

        // 按逗号分割键值对
        String[] pairs = content.split(",");
        for (String pair : pairs) {
            String[] keyValue = pair.split("=", 2);
            if (keyValue.length == 2) {
                String key = keyValue[0].trim();
                String value = keyValue[1].trim();

                // 检查键是否为敏感字段
                for (String sensitiveKey : sensitiveKeys) {
                    if (key.toLowerCase().contains(sensitiveKey.toLowerCase())) {
                        // 替换敏感值
                        result = result.replace("=" + value, "=" + replacement);
                        break;
                    }
                }
            }
        }

        return result;
    }

    /**
     * 过滤参数中的敏感信息
     */
    private String filterSensitiveArguments(String message, String argument) {
        String result = message;
        // 检查参数是否包含敏感关键词
        String[] replaceKeys = getReplaceKeys();
        // 合并所有需要替换的关键词
        List<String> allSensitiveKeys = new ArrayList<>();
        allSensitiveKeys.addAll(properties.getSensitiveKeys());
        allSensitiveKeys.addAll(Arrays.asList(replaceKeys));

        for (String key : allSensitiveKeys) {
            // 如果参数字符串中包含敏感关键词，进行模糊处理
            if (argument.toLowerCase().contains(key.toLowerCase())) {
                // 检查是否是键值对格式 "key=value" 或 "key:value"
                result = filterKeyValuePattern(result, argument, key);
            }
        }

        return result;
    }


    /**
     * 过滤键值对格式的敏感信息
     */
    private String filterKeyValuePattern(String message, String argument, String sensitiveKey) {
        String result = message;
        String replacement = properties.getReplacement();
        // 如果整个参数就是敏感值，则替换整个参数
        if (argument.toLowerCase().contains(sensitiveKey.toLowerCase()) &&
                !argument.contains("=") && !argument.contains(":")) {
            result = result.replace(argument, replacement);
            return result;
        }
        // 处理 "key=value" 格式
        String kvPattern = sensitiveKey + "\\s*=\\s*([^,}]*)";
        result = result.replaceAll(kvPattern, sensitiveKey + "=" + replacement);

        // 处理 "key:value" 格式
        String kvPattern2 = sensitiveKey + "\\s*:\\s*([^,}]*)";
        result = result.replaceAll(kvPattern2, sensitiveKey + ":" + replacement);
        return result;
    }
    /**
     * 加载配置
     */
    private LogFilterProperties loadConfiguration() {
        try {
            // 尝试通过ServiceLoader加载配置（如果在Spring环境中）
            ServiceLoader<LogFilterProperties> loader = ServiceLoader.load(LogFilterProperties.class);
            Iterator<LogFilterProperties> iterator = loader.iterator();
            if (iterator.hasNext()) {
                return iterator.next();
            }
        } catch (Exception e) {
            // 忽略异常，使用默认配置
        }
        return new LogFilterProperties();
    }

    /**
     * 获取替换关键词
     */
    private String[] getReplaceKeys() {
        if (properties != null && !properties.getReplaceKeys().isEmpty()) {
            return properties.getReplaceKeys().toArray(new String[0]);
        }
        return new String[0];
    }

    /**
     * 根据正则表达式过滤消息
     */
    private String filterByPatterns(String message) {
        if (properties != null && !properties.getPatterns().isEmpty()) {
            String filteredMessage = message;
            for (String pattern : properties.getPatterns()) {
                // 这里可以实现具体的正则表达式替换逻辑
                filteredMessage = filteredMessage.replaceAll(pattern, properties.getReplacement());
            }
            return filteredMessage;
        }
        return message;
    }
    /**
     * 判断是否为JSON格式的消息
     */
    private boolean isJsonMessage(String message) {
        String trimmed = message.trim();
        boolean isJsonObject = trimmed.startsWith("{") && trimmed.endsWith("}");
        boolean isJsonArray = trimmed.startsWith("[") && trimmed.endsWith("]");
        if (!isJsonObject && !isJsonArray || !trimmed.contains(":")) {
            return false;
        }
        return trimmed.indexOf(":") < trimmed.indexOf("=") || !trimmed.contains("=");
    }

}
