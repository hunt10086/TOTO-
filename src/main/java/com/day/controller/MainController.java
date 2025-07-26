package com.day.controller;

import com.day.annotion.AuthCheck;
import com.day.common.BaseResponse;
import com.day.common.ResultUtils;
import com.day.constant.UserConstant;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/main")
public class MainController {

    /**
     * 健康检查
     */
    @Operation(summary = "普通body请求+Param+Header+Path")
    @GetMapping("/health")
    public BaseResponse<String> health() {
        return ResultUtils.success("ok");
    }

    @GetMapping("/jj")
    public BaseResponse<String> jj() {
        return ResultUtils.success("ok");
    }
}

