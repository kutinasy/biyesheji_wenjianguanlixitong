package com.tenghui.dms.common;

import org.slf4j.MDC;

public final class TraceIdContext {

    private static final String TRACE_ID_KEY = "traceId";

    private TraceIdContext() {
    }

    public static void set(String traceId) {
        MDC.put(TRACE_ID_KEY, traceId);
    }

    public static String get() {
        return MDC.get(TRACE_ID_KEY);
    }

    public static void clear() {
        MDC.remove(TRACE_ID_KEY);
    }
}
