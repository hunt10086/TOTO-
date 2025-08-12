package com.day.service.impl;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.day.analyze.request.SpaceAnalyzeRequest;
import com.day.analyze.request.SpaceRankAnalyzeRequest;
import com.day.analyze.request.SpaceSizeAnalyzeRequest;
import com.day.analyze.request.SpaceUserAnalyzeRequest;
import com.day.analyze.response.*;
import com.day.domain.Picture;
import com.day.domain.Space;
import com.day.domain.User;
import com.day.exception.BusinessException;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.mapper.PictureMapper;
import com.day.mapper.SpaceAnalyzeMapper;
import com.day.mapper.UserMapper;
import com.day.service.SpaceAnalyzeService;
import com.day.service.SpaceService;
import com.day.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.day.constant.UserConstant.ADMIN_ROLE;

@Service
public class SpaceAnalyzeServiceImpl extends ServiceImpl<SpaceAnalyzeMapper, SpaceAnalyzeRequest>
        implements SpaceAnalyzeService {

    @Resource
    private SpaceService spaceService;

    @Resource
    private UserService userService;

    @Resource
    private UserMapper userMapper;

    @Resource
    private PictureMapper pictureMapper;


    @Override
    public SpaceUsageAnalyzeResponse getAnalyze(SpaceAnalyzeRequest spaceAnalyzeRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(spaceAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getCurrentUser(request);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        Long spaceId = spaceAnalyzeRequest.getSpaceId();

        if (spaceAnalyzeRequest.isQueryAll() || spaceAnalyzeRequest.isQueryPublic()) {
            boolean isAdmin = loginUser.getUserRole().equals(ADMIN_ROLE);
            ThrowUtils.throwIf(!isAdmin, ErrorCode.NO_AUTH_ERROR);

            QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
            queryWrapper.select("pic_size");
            if (!spaceAnalyzeRequest.isQueryAll()) {
                queryWrapper.isNull("space_id");
            }
            List<Object> list = pictureMapper.selectObjs(queryWrapper);
            long sum = list.stream().mapToLong(size -> size instanceof Long ? (Long) size : 0).sum();
            long count = list.size();
            SpaceUsageAnalyzeResponse response = new SpaceUsageAnalyzeResponse();
            response.setUsedSize(sum);
            response.setUsedCount(count);
            response.setMaxSize(null);
            response.setSizeUsageRatio(null);
            response.setMaxCount(null);
            response.setCountUsageRatio(null);
            return response;
        } else {
            ThrowUtils.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR);
            Space space = spaceService.getById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            spaceService.checkSpaceAuth(loginUser, space);

            // 构造返回结果
            SpaceUsageAnalyzeResponse response = new SpaceUsageAnalyzeResponse();
            response.setUsedSize(space.getTotalSize());
            response.setMaxSize(space.getMaxSize());
            // 后端直接算好百分比，这样前端可以直接展示
            double sizeUsageRatio = NumberUtil.round(space.getTotalSize() * 100.0 / space.getMaxSize(), 2).doubleValue();
            response.setSizeUsageRatio(sizeUsageRatio);
            response.setUsedCount(space.getTotalCount());
            response.setMaxCount(space.getMaxCount());
            double countUsageRatio = NumberUtil.round(space.getTotalCount() * 100.0 / space.getMaxCount(), 2).doubleValue();
            response.setCountUsageRatio(countUsageRatio);
            return response;
        }
    }

    @Override
    public List<SpaceCategoryAnalyzeResponse> getAnalyzeByCategory(SpaceAnalyzeRequest spaceAnalyzeRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(spaceAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
        checkSpaceAnalyzeAuth(spaceAnalyzeRequest, request);
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        fillAnalyzeQueryWrapper(spaceAnalyzeRequest, queryWrapper);
        queryWrapper.select("category as category", "count(*) as count", "sum(pic_size) as total_size").
                groupBy("category");
        return pictureMapper.selectMaps(queryWrapper)
                .stream().map(result -> {
                    String category = result.get("category") != null ? result.get("category").toString() : "未分类";
                    Long count = ((Number) result.get("count")).longValue();
                    Long totalSize = ((Number) result.get("total_size")).longValue();
                    return new SpaceCategoryAnalyzeResponse(category, count, totalSize);
                }).collect(Collectors.toList());
    }

    @Override
    public List<SpaceTagAnalyzeResponse> getAnalyzeByTag(SpaceAnalyzeRequest spaceAnalyzeRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(spaceAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(request == null, ErrorCode.NOT_LOGIN_ERROR);

        checkSpaceAnalyzeAuth(spaceAnalyzeRequest, request);
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        fillAnalyzeQueryWrapper(spaceAnalyzeRequest, queryWrapper);
        queryWrapper.select("tags");
        List<String> list = pictureMapper.selectObjs(queryWrapper)
                .stream()
                .filter(Objects::nonNull)
                .map(Object::toString)
                .toList();

        Map<String, Long> tagsMap = list.stream()
                .flatMap(tagJson -> JSONUtil.toList(tagJson, String.class).stream())
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        return tagsMap.entrySet().stream()
                .sorted((o1, o2) -> Long.compare(o2.getValue(), o1.getValue()))
                .map(entry -> new SpaceTagAnalyzeResponse(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
    }

    /**
     * 检查空间分析权限的方法
     *
     * @param spaceAnalyzeRequest 空间分析请求对象，包含分析参数
     * @param request             HTTP请求对象，用于获取当前用户信息
     */
    private void checkSpaceAnalyzeAuth(SpaceAnalyzeRequest spaceAnalyzeRequest, HttpServletRequest request) {
        // 获取当前登录用户信息
        User loginUser = userService.getCurrentUser(request);
        // 检查权限
        if (spaceAnalyzeRequest.isQueryAll() || spaceAnalyzeRequest.isQueryPublic()) {
            // 全空间分析或者公共图库权限校验：仅管理员可访问
            if (loginUser != null && !loginUser.getUserRole().equals(ADMIN_ROLE)) {
                // 如果用户不是管理员，抛出无权限异常
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权访问公共图库");
            }
        } else {
            // 私有空间权限校验
            // 获取空间ID
            Long spaceId = spaceAnalyzeRequest.getSpaceId();
            // 检查空间ID是否有效
            ThrowUtils.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR);
            // 根据空间ID获取空间信息
            Space space = spaceService.getById(spaceId);
            // 检查空间是否存在
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            // 检查当前用户是否为空间的所有者
            User user = userMapper.selectById(space.getUserId());
            if (user == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "用户不存在");
            }
            spaceService.checkSpaceAuth(loginUser, space);
        }
    }

    /**
     * 根据空间分析请求参数构建查询条件包装器
     * 该方法用于根据不同的查询条件设置QueryWrapper，实现对图片数据的筛选
     *
     * @param spaceAnalyzeRequest 空间分析请求对象，包含查询条件
     * @param queryWrapper        查询条件包装器，用于构建数据库查询条件
     */
    private static void fillAnalyzeQueryWrapper(SpaceAnalyzeRequest spaceAnalyzeRequest, QueryWrapper<Picture> queryWrapper) {
        // 如果是查询全部，则直接返回，不添加任何查询条件
        if (spaceAnalyzeRequest.isQueryAll()) {
            return;
        }
        // 如果是查询公开内容，则添加space_id为空的查询条件
        if (spaceAnalyzeRequest.isQueryPublic()) {
            queryWrapper.isNull("space_id");
            return;
        }
        // 获取指定的空间ID
        Long spaceId = spaceAnalyzeRequest.getSpaceId();
        // 如果空间ID不为空，则添加space_id等于指定值的查询条件
        if (spaceId != null) {
            queryWrapper.eq("space_id", spaceId);
            return;
        }
        // 如果以上条件都不满足，抛出参数异常，提示未指定查询范围
        throw new BusinessException(ErrorCode.PARAMS_ERROR, "未指定查询范围");
    }

    @Override
    public List<SpaceSizeAnalyzeResponse> getSpaceSizeAnalyze(SpaceSizeAnalyzeRequest spaceSizeAnalyzeRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(spaceSizeAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);

        // 检查权限
        checkSpaceAnalyzeAuth(spaceSizeAnalyzeRequest, request);

        // 构造查询条件
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        fillAnalyzeQueryWrapper(spaceSizeAnalyzeRequest, queryWrapper);

        // 查询所有符合条件的图片大小
        queryWrapper.select("pic_size");
        List<Long> picSizes = pictureMapper.selectObjs(queryWrapper)
                .stream()
                .map(size -> ((Number) size).longValue())
                .toList();

        // 定义分段范围，注意使用有序 Map
        Map<String, Long> sizeRanges = new LinkedHashMap<>();
        sizeRanges.put("<100KB", picSizes.stream().filter(size -> size < 100 * 1024).count());
        sizeRanges.put("100KB-500KB", picSizes.stream().filter(size -> size >= 100 * 1024 && size < 500 * 1024).count());
        sizeRanges.put("500KB-1MB", picSizes.stream().filter(size -> size >= 500 * 1024 && size < 1 * 1024 * 1024).count());
        sizeRanges.put(">1MB", picSizes.stream().filter(size -> size >= 1 * 1024 * 1024).count());

        // 转换为响应对象
        return sizeRanges.entrySet().stream()
                .map(entry -> new SpaceSizeAnalyzeResponse(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
    }

    @Override
    public List<SpaceUserAnalyzeResponse> getSpaceUserAnalyze(SpaceUserAnalyzeRequest spaceUserAnalyzeRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(spaceUserAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
        // 检查权限
        checkSpaceAnalyzeAuth(spaceUserAnalyzeRequest, request);

        // 构造查询条件
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        Long userId = spaceUserAnalyzeRequest.getUserId();
        queryWrapper.eq(ObjUtil.isNotNull(userId), "user_id", userId);
        fillAnalyzeQueryWrapper(spaceUserAnalyzeRequest, queryWrapper);

        // 分析维度：每日、每周、每月
        String timeDimension = spaceUserAnalyzeRequest.getTimeDimension();
        switch (timeDimension) {
            case "day":
                queryWrapper.select("DATE_FORMAT(create_time, '%Y-%m-%d') AS period", "COUNT(*) AS count");
                break;
            case "week":
                queryWrapper.select("YEARWEEK(create_time) AS period", "COUNT(*) AS count");
                break;
            case "month":
                queryWrapper.select("DATE_FORMAT(create_time, '%Y-%m') AS period", "COUNT(*) AS count");
                break;
            default:
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "不支持的时间维度");
        }

        // 分组和排序
        queryWrapper.groupBy("period").orderByAsc("period");

        // 查询结果并转换
        List<Map<String, Object>> queryResult = pictureMapper.selectMaps(queryWrapper);
        return queryResult.stream()
                .map(result -> {
                    String period = result.get("period").toString();
                    Long count = ((Number) result.get("count")).longValue();
                    return new SpaceUserAnalyzeResponse(period, count);
                })
                .collect(Collectors.toList());
    }

/**
 * 获取空间排行榜分析数据
 * @param spaceRankAnalyzeRequest 空间排行分析请求参数
 * @param request HTTP请求对象
 * @return 返回空间排行榜数据列表
 */
    @Override
    public List<Space> getSpaceRankAnalyze(SpaceRankAnalyzeRequest spaceRankAnalyzeRequest, HttpServletRequest request) {
    // 校验请求参数是否为空
        ThrowUtils.throwIf(spaceRankAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);

    // 获取当前登录用户信息
        User loginUser = userService.getCurrentUser(request);
// 仅管理员可查看空间排行，进行权限校验
        ThrowUtils.throwIf(!loginUser.getUserRole().equals(ADMIN_ROLE), ErrorCode.NO_AUTH_ERROR, "无权查看空间排行");

// 构造查询条件
        QueryWrapper<Space> queryWrapper = new QueryWrapper<>();
        queryWrapper.select("id", "space_name", "user_id", "total_size")
                .orderByDesc("total_size")
                .last("LIMIT " + spaceRankAnalyzeRequest.getTopN()); // 取前 N 名

// 查询结果
        return spaceService.list(queryWrapper);
    }

}
