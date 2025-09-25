package com.logfilter.utils;


import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * @author xiongbing
 * @date 2025/9/4 18:26
 * @description 日志过滤工具类
 */
public class LogFilterUtils {

    private final static String DEFAULT_REPLACEMENT = "******";

    public static <T> T extractParamsForLog(Object forLogData, String replacement, Function<String, Boolean> filter, Class<T> clazz, String... matchValues) {
        JSONObject data = JSONUtil.parseObj(forLogData);
        data.forEach((key,value) -> {
            if (filter.apply(key) || matchParamKey(value, matchValues)) {
                data.set(key, replacement);
            }
        });
        return JSONUtil.toBean(data, clazz);
    }

    public static String extractParamsForLog(Object forLogData, String replacement, String... matchValues) {
        return extractParamsForLog(forLogData, replacement, (key) -> false,String.class,matchValues);
    }

    public static String extractParamsForLog(Object forLogData, String replacement,Function<String, Boolean> filter, String... matchValues) {
        return extractParamsForLog(forLogData, replacement, filter,String.class,matchValues);
    }

    public static String extractParamsForLog(Object forLogData, Function<String, Boolean> filter, String... matchValues) {
        return extractParamsForLog(forLogData, DEFAULT_REPLACEMENT, filter,String.class, matchValues);
    }

    public static void extractParamsForLog(Object forLogData, BiFunction<String, Object, Object> action) {
        JSONObject data = JSONUtil.parseObj(forLogData);
        data.replaceAll(action);
    }
    private static boolean matchParamKey(Object value, String... matchValues) {
        if (matchValues == null || !(value instanceof String)) {
            return false;
        }
        for (String m : matchValues) {
            String v = (String)value;
            if (v.contains(m) && v.length() > 100) {
                return true;
            }
        }
        return false;
    }
}
