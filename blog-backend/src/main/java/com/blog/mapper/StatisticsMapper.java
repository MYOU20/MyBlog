package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.pojo.entity.Statistics;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;

@Mapper
public interface StatisticsMapper extends BaseMapper<Statistics> {
    void incrementPV(@Param("statDate") LocalDate statDate, @Param("path") String path);
    void updateUV(@Param("statDate") LocalDate statDate, @Param("path") String path, @Param("uvCount") Long uvCount);
    void insertOrUpdateStatistics(@Param("statDate") LocalDate statDate, @Param("path") String path, 
                                  @Param("pvCount") Long pvCount, @Param("uvCount") Long uvCount);
}







