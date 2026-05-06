package com.blog.controller.admin;

import com.blog.annotation.RequireAdmin;
import com.blog.common.Result;
import com.blog.service.PVUVService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

/**
 * 后台统计 Controller
 * 提供 PV/UV 访问量统计数据接口，仅限管理员访问。
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/statistics")
@CrossOrigin
@RequireAdmin
public class AdminStatisticsController {

    @Autowired
    private PVUVService pvuvService;

    /**
     * 获取今日整体 PV/UV 统计数据
     */
    @GetMapping("/today")
    public Result<Map<String, Object>> getTodayStatistics() {
        Map<String, Object> statistics = pvuvService.getTodayStatistics(null);
        return Result.success(statistics);
    }

    /**
     * 获取今日指定路径的 PV/UV 统计数据
     */
    @GetMapping("/today/{path}")
    public Result<Map<String, Object>> getTodayStatisticsByPath(@PathVariable String path) {
        Map<String, Object> statistics = pvuvService.getTodayStatistics(path);
        return Result.success(statistics);
    }

    /**
     * 获取指定日期的整体 PV/UV 统计数据
     */
    @GetMapping("/date/{date}")
    public Result<Map<String, Object>> getStatisticsByDate(@PathVariable String date) {
        LocalDate localDate = LocalDate.parse(date);
        Map<String, Object> statistics = pvuvService.getStatistics(localDate, null);
        return Result.success(statistics);
    }

    /**
     * 获取指定日期和路径的 PV/UV 统计数据
     */
    @GetMapping("/date/{date}/path/{path}")
    public Result<Map<String, Object>> getStatisticsByDateAndPath(
            @PathVariable String date,
            @PathVariable String path) {
        LocalDate localDate = LocalDate.parse(date);
        Map<String, Object> statistics = pvuvService.getStatistics(localDate, path);
        return Result.success(statistics);
    }
}



































