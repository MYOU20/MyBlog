package com.blog.interceptor;

import com.blog.trace.TraceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 链路追踪拦截器
 * 用于生成或传递 traceId / spanId，实现请求全链路追踪
 */
@Slf4j
@Component
public class TraceInterceptor implements HandlerInterceptor {

    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    private static final String SPAN_ID_HEADER = "X-Span-Id";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 忽略 OPTIONS 请求（CORS 预检）
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 从请求头中获取上游传递的 traceId 和 parentSpanId
        String traceId = request.getHeader(TRACE_ID_HEADER);
        String parentSpanId = request.getHeader(SPAN_ID_HEADER);

        // 如果没有 traceId，则生成一个新的（代表新链路起点）
        if (traceId == null || traceId.trim().isEmpty()) {
            traceId = TraceContext.generateTraceId();
        }

        // 设置当前线程上下文的追踪信息
        TraceContext.setTraceId(traceId);
        TraceContext.setParentSpanId(parentSpanId);
        TraceContext.setSpanId(TraceContext.generateSpanId());

        // 将 traceId 和当前 spanId 写入响应头，便于前端或下游调试
        response.setHeader(TRACE_ID_HEADER, traceId);
        response.setHeader(SPAN_ID_HEADER, TraceContext.getSpanId());

        log.info("[TRACE] 请求开始 - traceId: {}, spanId: {}, parentSpanId: {}, path: {}, method: {}",
                traceId, TraceContext.getSpanId(), parentSpanId, request.getRequestURI(), request.getMethod());

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        int status = response.getStatus();
        String exceptionInfo = ex != null ? "异常: " + ex.getMessage() : "正常";

        log.info("[TRACE] 请求结束 - traceId: {}, spanId: {}, status: {}, result: {}",
                TraceContext.getTraceId(), TraceContext.getSpanId(), status, exceptionInfo);

        // 清理 ThreadLocal，防止内存泄漏
        TraceContext.clear();
    }
}