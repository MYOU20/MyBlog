package com.blog.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.blog.pojo.entity.Statistics;
import com.blog.pojo.entity.VisitLog;
import com.blog.mapper.StatisticsMapper;
import com.blog.mapper.VisitLogMapper;
import com.blog.service.StatisticsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class StatisticsServiceImpl extends ServiceImpl<StatisticsMapper, Statistics> implements StatisticsService {

    @Autowired
    private StatisticsMapper statisticsMapper;

    @Autowired
    private VisitLogMapper visitLogMapper;

    /**
     * 异步记录页面访问（PV/UV）
     * 注意：由于 @Async 和 @Transactional 不能直接共用，
     * 此方法本身不开启事务，而是依赖内部调用带事务的方法。
     */
    @Override
    @Async
    public void recordPageView(String path, String ipAddress, String userAgent) {
        try {
            // 委托给带事务的私有方法
            doRecordPageView(path, ipAddress, userAgent);
        } catch (Exception e) {
            log.error("记录PV/UV失败", e);
        }
    }

    /**
     * 实际执行记录逻辑，带事务控制
     */
    @Transactional(rollbackFor = Exception.class)
    private void doRecordPageView(String path, String ipAddress, String userAgent) {
        LocalDate today = LocalDate.now();

        // 记录访问日志
        VisitLog visitLog = new VisitLog();
        visitLog.setVisitDate(today);
        visitLog.setPath(path);
        visitLog.setIpAddress(ipAddress);
        visitLog.setUserAgent(userAgent);
        visitLogMapper.insert(visitLog);

        // 增加 PV
        statisticsMapper.incrementPV(today, path);

        // 检查是否为新 UV（该 IP 今天是否访问过该路径）
        boolean isNewUV = !visitLogMapper.existsVisit(today, path, ipAddress);
        if (isNewUV) {
            // 更新 UV
            Long uvCount = visitLogMapper.countDistinctUV(today, path);
            statisticsMapper.updateUV(today, path, uvCount);
        }

        // 同时记录全站统计（path 为 null）
        statisticsMapper.incrementPV(today, null);
        boolean isNewSiteUV = !visitLogMapper.existsVisit(today, null, ipAddress);
        if (isNewSiteUV) {
            Long siteUVCount = visitLogMapper.countDistinctUV(today, null);
            statisticsMapper.updateUV(today, null, siteUVCount);
        }
    }

    @Override
    public Map<String, Object> getStatistics(LocalDate date, String path) {
        Statistics statistics = lambdaQuery()
                .eq(Statistics::getStatDate, date)
                .eq(path != null, Statistics::getPath, path)
                .isNull(path == null, Statistics::getPath)
                .one();

        Map<String, Object> result = new HashMap<>();
        if (statistics != null) {
            result.put("pv", statistics.getPvCount());
            result.put("uv", statistics.getUvCount());
        } else {
            result.put("pv", 0);
            result.put("uv", 0);
        }
        result.put("date", date);
        result.put("path", path);
        return result;
    }

    @Override
    public Map<String, Object> getStatisticsRange(LocalDate startDate, LocalDate endDate, String path) {
        // TODO: 实现日期范围统计
        return new HashMap<>();
    }
}