package com.blog.event;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.context.ApplicationEvent;

@Data
@EqualsAndHashCode(callSuper = false)
public class PageViewEvent extends ApplicationEvent {
    private String path;
    private String ipAddress;
    private String userAgent;

    public PageViewEvent(Object source, String path, String ipAddress, String userAgent) {
        super(source);
        this.path = path;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
    }
}