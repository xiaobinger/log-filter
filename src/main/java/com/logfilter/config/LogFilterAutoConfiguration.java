package com.logfilter.config;

import ch.qos.logback.classic.LoggerContext;
import com.logfilter.bean.SensitiveDataConverter;
import com.logfilter.properties.LogFilterProperties;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.cloud.context.scope.refresh.RefreshScopeRefreshedEvent;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;

/**
 * @author xiongbing
 * @date 2025/9/5 10:55
 * @description
 */
@Configuration
@EnableConfigurationProperties(LogFilterProperties.class)
@ConditionalOnProperty(prefix = "log.filter", name = "enabled", havingValue = "true")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class LogFilterAutoConfiguration {
    @Resource
    private LogFilterProperties logFilterProperties;

    // 监听配置变化
    @EventListener
    public void handleRefreshEvent(RefreshScopeRefreshedEvent event) {
        // 配置刷新事件
        SensitiveDataConverter.setProperties(logFilterProperties);
        System.out.println("LogFilter configuration refreshed");
    }

    @PostConstruct
    public void init() {
        SensitiveDataConverter.setProperties(logFilterProperties);
    }

}
