package com.day.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.day.analyze.request.SpaceAnalyzeRequest;
import com.day.analyze.request.SpaceRankAnalyzeRequest;
import com.day.analyze.request.SpaceSizeAnalyzeRequest;
import com.day.analyze.request.SpaceUserAnalyzeRequest;
import com.day.analyze.response.*;
import com.day.domain.Space;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

public interface SpaceAnalyzeService extends IService<SpaceAnalyzeRequest> {

    SpaceUsageAnalyzeResponse getAnalyze(SpaceAnalyzeRequest spaceAnalyzeRequest, HttpServletRequest request);

    List<SpaceCategoryAnalyzeResponse> getAnalyzeByCategory(SpaceAnalyzeRequest spaceAnalyzeRequest, HttpServletRequest request);

    List<SpaceTagAnalyzeResponse> getAnalyzeByTag(SpaceAnalyzeRequest spaceAnalyzeRequest, HttpServletRequest request);

    List<SpaceSizeAnalyzeResponse> getSpaceSizeAnalyze(SpaceSizeAnalyzeRequest spaceSizeAnalyzeRequest, HttpServletRequest request);

    List<SpaceUserAnalyzeResponse> getSpaceUserAnalyze(SpaceUserAnalyzeRequest spaceUserAnalyzeRequest, HttpServletRequest request);

    List<Space> getSpaceRankAnalyze(SpaceRankAnalyzeRequest spaceRankAnalyzeRequest, HttpServletRequest request);
}
