package com.tenghui.dms.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {

    private int code;
    private String message;
    private T data;
    private String traceId;

    public static <T> ApiResponse<T> success(T data, String traceId) {
        return ApiResponse.<T>builder().code(0).message("success").data(data).traceId(traceId).build();
    }

    public static <T> ApiResponse<T> success(String message, T data, String traceId) {
        return ApiResponse.<T>builder().code(0).message(message).data(data).traceId(traceId).build();
    }

    public static <T> ApiResponse<T> error(int code, String message, String traceId) {
        return ApiResponse.<T>builder().code(code).message(message).traceId(traceId).build();
    }
}
