package com.day.controller;

import com.day.common.BaseResponse;
import com.day.common.ResultUtils;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/main")
//@Tag(name = "主要接口", description = "系统主要功能接口")
public class MainController {

    /**
     * 健康检查
     */
    @Operation(summary = "健康检查", description = "系统健康状态检查")
    @GetMapping("/health")
    public BaseResponse<String> health() {
        return ResultUtils.success("ok");
    }

    @GetMapping("/jj")
    @Operation(summary = "测试接口", description = "系统测试接口")
    public BaseResponse<String> jj() {
        return ResultUtils.success("ok");
    }
}

