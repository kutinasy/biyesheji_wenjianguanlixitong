package com.tenghui.dms.controller;

import com.tenghui.dms.common.ApiResponse;
import com.tenghui.dms.common.TraceIdContext;
import com.tenghui.dms.dto.IdNameOption;
import com.tenghui.dms.dto.UserOption;
import com.tenghui.dms.service.OptionService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/options")
@RequiredArgsConstructor
public class OptionController {

    private final OptionService optionService;

    @GetMapping("/projects")
    public ApiResponse<List<IdNameOption>> projects() {
        return ApiResponse.success(optionService.projectOptions(), TraceIdContext.get());
    }

    @GetMapping("/categories")
    public ApiResponse<List<IdNameOption>> categories() {
        return ApiResponse.success(optionService.categoryOptions(), TraceIdContext.get());
    }

    @GetMapping("/departments")
    public ApiResponse<List<IdNameOption>> departments() {
        return ApiResponse.success(optionService.departmentOptions(), TraceIdContext.get());
    }

    @GetMapping("/users")
    public ApiResponse<List<UserOption>> users() {
        return ApiResponse.success(optionService.userOptions(), TraceIdContext.get());
    }
}
