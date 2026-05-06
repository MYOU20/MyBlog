package com.blog.service.impl;

import com.blog.mapper.StatisticsMapper;
import com.blog.service.PVUVService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * PV/UV统计服务实现
 * 使用Redis进行实时统计，定时同步到数据库
 */
@Slf4j
@Service
public class PVUVServiceImpl implements PVUVService {
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    @Autowired
    private StatisticsMapper statisticsMapper;
    
    private static final String PV_KEY_PREFIX = "pv:";
    private static final String UV_KEY_PREFIX = "uv:";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    
    @Override
    public void recordVisit(String path, String ipAddress) {
        LocalDate today = LocalDate.now();
        String dateStr = today.format(DATE_FORMATTER);
        
        // 规范化路径（null表示全站）
        String normalizedPath = path == null ? "site" : path;
        
        // PV统计（使用increment）
        String pvKey = PV_KEY_PREFIX + dateStr + ":" + normalizedPath;
        redisTemplate.opsForValue().increment(pvKey);
        redisTemplate.expire(pvKey, 31, TimeUnit.DAYS); // 保留31天
        
        // UV统计（使用Set存储IP地址）
        String uvKey = UV_KEY_PREFIX + dateStr + ":" + normalizedPath;
        redisTemplate.opsForSet().add(uvKey, ipAddress);
        redisTemplate.expire(uvKey, 31, TimeUnit.DAYS);
        
        log.debug("记录访问 - 日期: {}, 路径: {}, IP: {}", dateStr, normalizedPath, ipAddress);
    }
    
    @Override
    public Map<String, Object> getTodayStatistics(String path) {
        return getStatistics(LocalDate.now(), path);
    }
    
    @Override
    public Map<String, Object> getStatistics(LocalDate date, String path) {
        String dateStr = date.format(DATE_FORMATTER);
        String normalizedPath = path == null ? "site" : path;
        
        // 从Redis获取PV
        String pvKey = PV_KEY_PREFIX + dateStr + ":" + normalizedPath;
        Object pvObj = redisTemplate.opsForValue().get(pvKey);
        Long pvCount = pvObj != null ? Long.valueOf(pvObj.toString()) : 0L;
        
        // 从Redis获取UV（使用Set大小）
        String uvKey = UV_KEY_PREFIX + dateStr + ":" + normalizedPath;
        Long uvCount = redisTemplate.opsForSet().size(uvKey);
        if (uvCount == null) {
            uvCount = 0L;
        }
        
        // 如果Redis中没有数据，尝试从数据库加载
        if (pvCount == 0 && uvCount == 0) {
            // 可以从数据库加载历史数据到Redis
            // 这里暂时返回0
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("date", dateStr);
        result.put("path", path);
        result.put("pvCount", pvCount);
        result.put("uvCount", uvCount);
        
        return result;
    }
    
    /**
     * 定时同步Redis数据到数据库
     * 每小时执行一次
     */
    @Override
    @Scheduled(cron = "0 0 * * * ?") // 每小时整点执行
    public void syncToDatabase() {
        log.info("开始同步PV/UV数据到数据库");
        
        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);
        
        // 同步昨天的数据（今天的数据实时更新，暂时不同步）
        syncDateToDatabase(yesterday);
        
        log.info("PV/UV数据同步完成");
    }
    
    /**
     * 同步指定日期的数据到数据库
     */
    private void syncDateToDatabase(LocalDate date) {
        String dateStr = date.format(DATE_FORMATTER);
        
        // 获取该日期的所有PV/UV键
        String pvPattern = PV_KEY_PREFIX + dateStr + ":*";
        
        Set<String> pvKeys = redisTemplate.keys(pvPattern);
        
        // 遍历所有路径进行同步
        for (String pvKey : pvKeys) {
            String path = extractPathFromKey(pvKey, PV_KEY_PREFIX + dateStr + ":");
            String dbPath = "site".equals(path) ? null : path;
            
            // 获取PV
            Object pvObj = redisTemplate.opsForValue().get(pvKey);
            Long pvCount = pvObj != null ? Long.valueOf(pvObj.toString()) : 0L;
            
            // 获取UV
            String uvKey = UV_KEY_PREFIX + dateStr + ":" + path;
            Long uvCount = redisTemplate.opsForSet().size(uvKey);
            if (uvCount == null) {
                uvCount = 0L;
            }
            
            // 插入或更新数据库（使用ON DUPLICATE KEY UPDATE）
            statisticsMapper.insertOrUpdateStatistics(date, dbPath, pvCount, uvCount);
            
            log.debug("同步数据到数据库 - 日期: {}, 路径: {}, PV: {}, UV: {}", 
                    dateStr, dbPath, pvCount, uvCount);
        }
    }
    
    private String extractPathFromKey(String key, String prefix) {
        return key.substring(prefix.length());
    }
}
