package com.blog.listener;

import com.blog.event.PageViewEvent;
import com.blog.service.StatisticsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class PageViewEventListener {
    
    @Autowired
    private StatisticsService statisticsService;
    
    @Async
    @EventListener
    public void handlePageViewEvent(PageViewEvent event) {
        log.debug("处理页面访问事件: path={}, ip={}", event.getPath(), event.getIpAddress());
        statisticsService.recordPageView(event.getPath(), event.getIpAddress(), event.getUserAgent());
    }
}
