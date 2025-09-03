package com.day.controller;

import com.day.analyze.request.*;
import com.day.analyze.response.*;
import com.day.common.BaseResponse;
import com.day.common.ResultUtils;
import com.day.domain.Space;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.service.SpaceAnalyzeService;
import com.day.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/space/analyze")
//@Tag(name = "空间分析", description = "空间数据分析相关接口")
public class SpaceAnalyzeController {

    @Resource
    private SpaceAnalyzeService spaceAnalyzeService;

    @Resource
    private UserService userService;

    /**
     * 获取空间使用状态
     */
    @PostMapping("/usage")
    @Operation(summary = "获取空间使用分析", description = "分析空间的使用情况和统计数据")
    public BaseResponse<SpaceUsageAnalyzeResponse> getSpaceUsageAnalyze(
            @RequestBody SpaceUsageAnalyzeRequest spaceUsageAnalyzeRequest,
            HttpServletRequest request
    ) {
        ThrowUtils.throwIf(spaceUsageAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
        SpaceUsageAnalyzeResponse spaceUsageAnalyze = spaceAnalyzeService.getAnalyze(spaceUsageAnalyzeRequest, request);
        return ResultUtils.success(spaceUsageAnalyze);
    }

    @PostMapping("/category")
    @Operation(summary = "获取空间分类分析", description = "按分类统计分析空间数据")
    public BaseResponse<List<SpaceCategoryAnalyzeResponse>> getSpaceCategoryAnalyze(@RequestBody SpaceCategoryAnalyzeRequest spaceCategoryAnalyzeRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(spaceCategoryAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
        List<SpaceCategoryAnalyzeResponse> resultList = spaceAnalyzeService.getAnalyzeByCategory(spaceCategoryAnalyzeRequest, request);
        return ResultUtils.success(resultList);
    }

    @PostMapping("/tag")
    @Operation(summary = "获取空间标签分析", description = "按标签统计分析空间数据")
    public BaseResponse<List<SpaceTagAnalyzeResponse>> getSpaceTagAnalyze(@RequestBody SpaceTagAnalyzeRequest spaceTagAnalyzeRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(spaceTagAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
        List<SpaceTagAnalyzeResponse> resultList = spaceAnalyzeService.getAnalyzeByTag(spaceTagAnalyzeRequest, request);
        return ResultUtils.success(resultList);
    }

    @PostMapping("/size")
    @Operation(summary = "获取空间大小分析", description = "分析空间存储大小使用情况")
    public BaseResponse<List<SpaceSizeAnalyzeResponse>> getSpaceSizeAnalyze(@RequestBody SpaceSizeAnalyzeRequest spaceSizeAnalyzeRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(spaceSizeAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
        List<SpaceSizeAnalyzeResponse> resultList = spaceAnalyzeService.getSpaceSizeAnalyze(spaceSizeAnalyzeRequest, request);
        return ResultUtils.success(resultList);
    }

    @PostMapping("/user")
    @Operation(summary = "获取空间用户分析", description = "分析空间用户活跃度和使用情况")
    public BaseResponse<List<SpaceUserAnalyzeResponse>> getSpaceUserAnalyze(@RequestBody SpaceUserAnalyzeRequest spaceUserAnalyzeRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(spaceUserAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
        List<SpaceUserAnalyzeResponse> resultList = spaceAnalyzeService.getSpaceUserAnalyze(spaceUserAnalyzeRequest, request);
        return ResultUtils.success(resultList);
    }

    @PostMapping("/rank")
    @Operation(summary = "获取空间排名分析", description = "获取空间使用排名和热度分析")
    public BaseResponse<List<Space>> getSpaceRankAnalyze(@RequestBody SpaceRankAnalyzeRequest spaceRankAnalyzeRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(spaceRankAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
        List<Space> resultList = spaceAnalyzeService.getSpaceRankAnalyze(spaceRankAnalyzeRequest, request);
        return ResultUtils.success(resultList);
    }





}
