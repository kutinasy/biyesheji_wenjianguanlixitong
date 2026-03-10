package com.tenghui.dms.interceptor;

import com.tenghui.dms.common.TraceIdContext;
import com.tenghui.dms.entity.LogOperation;
import com.tenghui.dms.mapper.LogOperationMapper;
import com.tenghui.dms.security.JwtUserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.concurrent.TimeUnit;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class OperationLogInterceptor implements HandlerInterceptor {

    private static final String START_TIME_KEY = "op_start_time";

    private final LogOperationMapper logOperationMapper;

    public OperationLogInterceptor(LogOperationMapper logOperationMapper) {
        this.logOperationMapper = logOperationMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_TIME_KEY, System.nanoTime());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Object startObj = request.getAttribute(START_TIME_KEY);
        long durationMs = 0L;
        if (startObj instanceof Long startNano) {
            durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNano);
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Long userId = null;
        String username = "anonymous";
        if (authentication != null && authentication.getPrincipal() instanceof JwtUserPrincipal principal) {
            userId = principal.userId();
            username = principal.username();
        }

        LogOperation operation = new LogOperation();
        operation.setUserId(userId);
        operation.setUsername(username);
        operation.setRequestMethod(request.getMethod());
        operation.setRequestPath(request.getRequestURI());
        operation.setRequestIp(request.getRemoteAddr());
        operation.setStatusCode(response.getStatus());
        operation.setSuccessFlag(response.getStatus() < 400 ? 1 : 0);
        operation.setDurationMs(durationMs);
        operation.setTraceId(TraceIdContext.get());

        try {
            logOperationMapper.insert(operation);
        } catch (Exception ignored) {
            // keep request path unaffected by audit write failures
        }
    }
}
