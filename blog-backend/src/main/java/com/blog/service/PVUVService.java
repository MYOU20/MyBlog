package com.blog.service;

import java.time.LocalDate;
import java.util.Map;

/**
 * PV/UV统计服务接口
 * 使用Redis进行实时统计，支持按日期和路径统计
 */
public interface PVUVService {
    
    /**
     * 记录访问
     * @param path 访问路径
     * @param ipAddress IP地址
     */
    void recordVisit(String path, String ipAddress);
    
    /**
     * 获取今日统计（PV/UV统计）
     * @param path 访问路径，null表示全站统计
     * @return 统计数据
     */
    Map<String, Object> getTodayStatistics(String path);
    
    /**
     * 获取指定日期的统计（PV/UV统计）
     * @param date 日期
     * @param path 访问路径，null表示全站统计
     * @return 统计数据
     */
    Map<String, Object> getStatistics(LocalDate date, String path);
    
    /**
     * 定时同步Redis中的数据到数据库（用于持久化统计数据）
     */
    void syncToDatabase();
}
