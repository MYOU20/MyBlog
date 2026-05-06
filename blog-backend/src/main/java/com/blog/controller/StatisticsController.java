package com.blog.controller;

import com.blog.common.Result;
import com.blog.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/statistics")
@CrossOrigin
public class StatisticsController {
    
    @Autowired
    private StatisticsService statisticsService;
    
    @GetMapping
    public Result<Map<String, Object>> getStatistics(
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String path) {
        LocalDate statDate = date != null ? LocalDate.parse(date) : LocalDate.now();
        Map<String, Object> statistics = statisticsService.getStatistics(statDate, path);
        return Result.success(statistics);
    }
}



















































