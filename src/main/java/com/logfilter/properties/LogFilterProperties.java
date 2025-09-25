package com.logfilter.properties;

import cn.hutool.core.collection.ListUtil;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * @author xiongbing
 * @date 2025/9/5 10:52
 * @description
 */
@Data
@Component
@RefreshScope
@ConfigurationProperties(prefix = "log.filter")
public class LogFilterProperties {
    /**
     * 是否启用日志过滤
     */
    private boolean enabled = true;
    /**
     * 敏感字段列表
     */
    private List<String> sensitiveKeys = ListUtil.of("NAMESRV_ADDR","SecretKey","AccessKey");

    /**
     * 需要替换的关键词列表
     */
    private List<String> replaceKeys = new ArrayList<>();

    /**
     * 需要匹配的正则表达式列表
     */
    private List<String> patterns = new ArrayList<>();
    /**
     * 替换字符串占位符
     */
    private String replacement = "******";

}
