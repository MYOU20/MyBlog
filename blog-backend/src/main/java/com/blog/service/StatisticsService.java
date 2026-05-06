package com.blog.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.blog.pojo.entity.Statistics;

import java.time.LocalDate;
import java.util.Map;

public interface StatisticsService extends IService<Statistics> {
    void recordPageView(String path, String ipAddress, String userAgent);
    Map<String, Object> getStatistics(LocalDate date, String path);
    Map<String, Object> getStatisticsRange(LocalDate startDate, LocalDate endDate, String path);
}



















































