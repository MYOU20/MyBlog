package com.blog.trace;

import lombok.Data;
import org.slf4j.MDC;

import java.util.UUID;

@Data
public class TraceContext {
    private static final String TRACE_ID_KEY = "traceId";
    private static final String SPAN_ID_KEY = "spanId";
    private static final String PARENT_SPAN_ID_KEY = "parentSpanId";

    public static String generateTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static String generateSpanId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    public static void setTraceId(String traceId) {
        MDC.put(TRACE_ID_KEY, traceId);
    }

    public static String getTraceId() {
        return MDC.get(TRACE_ID_KEY);
    }

    public static void setSpanId(String spanId) {
        MDC.put(SPAN_ID_KEY, spanId);
    }

    public static String getSpanId() {
        return MDC.get(SPAN_ID_KEY);
    }

    public static void setParentSpanId(String parentSpanId) {
        MDC.put(PARENT_SPAN_ID_KEY, parentSpanId);
    }

    public static String getParentSpanId() {
        return MDC.get(PARENT_SPAN_ID_KEY);
    }

    public static void clear() {
        MDC.clear();
    }

    public static void initTrace() {
        if (getTraceId() == null) {
            setTraceId(generateTraceId());
        }
        setSpanId(generateSpanId());
    }
}



















































