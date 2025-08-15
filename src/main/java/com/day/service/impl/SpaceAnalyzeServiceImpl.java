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


/**
 * 获取空间使用分析信息的方法
 * @param spaceAnalyzeRequest 空间分析请求参数，包含查询条件
 * @param request HTTP请求对象，用于获取当前用户信息
 * @return SpaceUsageAnalyzeResponse 空间使用分析结果，包含已使用大小、数量、最大限制及使用比例等信息
 */
    @Override
    public SpaceUsageAnalyzeResponse getAnalyze(SpaceAnalyzeRequest spaceAnalyzeRequest, HttpServletRequest request) {
    // 校验请求参数是否为空
        ThrowUtils.throwIf(spaceAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
    // 获取当前登录用户
        User loginUser = userService.getCurrentUser(request);
    // 校验用户是否登录
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
    // 获取空间ID
        Long spaceId = spaceAnalyzeRequest.getSpaceId();

    // 判断是否查询所有空间或公共空间
        if (spaceAnalyzeRequest.isQueryAll() || spaceAnalyzeRequest.isQueryPublic()) {
        // 检查用户是否为管理员
            boolean isAdmin = loginUser.getUserRole().equals(ADMIN_ROLE);
            ThrowUtils.throwIf(!isAdmin, ErrorCode.NO_AUTH_ERROR);

        // 构建查询条件，只查询图片大小
            QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
            queryWrapper.select("pic_size");
        // 如果不是查询所有空间，则只查询无空间ID的图片
            if (!spaceAnalyzeRequest.isQueryAll()) {
                queryWrapper.isNull("space_id");
            }
        // 执行查询并获取结果列表
            List<Object> list = pictureMapper.selectObjs(queryWrapper);
        // 计算总大小和数量
            long sum = list.stream().mapToLong(size -> size instanceof Long ? (Long) size : 0).sum();
            long count = list.size();
        // 构造并返回响应对象
            SpaceUsageAnalyzeResponse response = new SpaceUsageAnalyzeResponse();
            response.setUsedSize(sum);
            response.setUsedCount(count);
            response.setMaxSize(null);
            response.setSizeUsageRatio(null);
            response.setMaxCount(null);
            response.setCountUsageRatio(null);
            return response;
        } else {
        // 校验空间ID参数
            ThrowUtils.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR);
        // 根据ID获取空间信息
            Space space = spaceService.getById(spaceId);
        // 校验空间是否存在
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        // 检查用户是否有权限访问该空间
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

/**
 * 根据分类获取空间分析数据
 * @param spaceAnalyzeRequest 空间分析请求参数
 * @param request HTTP请求对象
 * @return 分类分析响应列表
 */
    @Override
    public List<SpaceCategoryAnalyzeResponse> getAnalyzeByCategory(SpaceAnalyzeRequest spaceAnalyzeRequest, HttpServletRequest request) {
    // 参数校验：如果请求参数为空，则抛出参数错误异常
        ThrowUtils.throwIf(spaceAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
    // 检查用户是否有权限进行空间分析
        checkSpaceAnalyzeAuth(spaceAnalyzeRequest, request);
    // 创建查询条件构造器
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
    // 填充查询条件
        fillAnalyzeQueryWrapper(spaceAnalyzeRequest, queryWrapper);
    // 设置查询字段：分类、数量、总大小，并按分类分组
        queryWrapper.select("category as category", "count(*) as count", "sum(pic_size) as total_size").
                groupBy("category");
    // 执行查询并将结果转换为流处理
        return pictureMapper.selectMaps(queryWrapper)
            // 流式处理每个结果
                .stream().map(result -> {
                // 获取分类名称，如果为空则设为"未分类"
                    String category = result.get("category") != null ? result.get("category").toString() : "未分类";
                // 获取图片数量
                    Long count = ((Number) result.get("count")).longValue();
                // 获取图片总大小
                    Long totalSize = ((Number) result.get("total_size")).longValue();
                // 构建并返回分类分析响应对象
                    return new SpaceCategoryAnalyzeResponse(category, count, totalSize);
                }).collect(Collectors.toList());
    }

    @Override
    /**
     * 根据标签获取空间分析结果
     * @param spaceAnalyzeRequest 空间分析请求参数，包含分析所需的条件信息
     * @param request HTTP请求对象，用于获取用户信息和验证权限
     * @return 返回标签分析响应列表，每个响应包含标签名称和出现次数
     * @throws ErrorCode.PARAMS_ERROR 当请求参数为null时抛出
     * @throws ErrorCode.NOT_LOGIN_ERROR 当请求对象为null时抛出
     */
    public List<SpaceTagAnalyzeResponse> getAnalyzeByTag(SpaceAnalyzeRequest spaceAnalyzeRequest, HttpServletRequest request) {
        // 检查请求参数是否为null，为null则抛出参数错误异常
        ThrowUtils.throwIf(spaceAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
        // 检查请求对象是否为null，为null则抛出未登录异常
        ThrowUtils.throwIf(request == null, ErrorCode.NOT_LOGIN_ERROR);

        // 检查用户是否有权限进行空间分析
        checkSpaceAnalyzeAuth(spaceAnalyzeRequest, request);
        // 创建查询条件构造器
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        // 填充查询条件
        fillAnalyzeQueryWrapper(spaceAnalyzeRequest, queryWrapper);
        // 设置只查询tags字段
        queryWrapper.select("tags");
        // 查询所有符合条件的图片标签数据
        List<String> list = pictureMapper.selectObjs(queryWrapper)
                .stream() // 转换为流
                .filter(Objects::nonNull) // 过滤掉null值
                .map(Object::toString) // 将对象转换为字符串
                .toList(); // 收集为列表

        // 统计每个标签出现的次数
        Map<String, Long> tagsMap = list.stream()
                .flatMap(tagJson -> JSONUtil.toList(tagJson, String.class).stream()) // 将JSON格式的标签列表转换为流
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting())); // 按标签分组并计数

        // 将统计结果按出现次数降序排序，并转换为响应对象列表
        return tagsMap.entrySet().stream()
                .sorted((o1, o2) -> Long.compare(o2.getValue(), o1.getValue())) // 按值降序排序
                .map(entry -> new SpaceTagAnalyzeResponse(entry.getKey(), entry.getValue())) // 转换为响应对象
                .collect(Collectors.toList()); // 收集为列表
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

/**
 * 获取空间大小分析结果
 * @param spaceSizeAnalyzeRequest 空间大小分析请求参数
 * @param request HTTP请求对象
 * @return 返回空间大小分析结果列表
 */
    @Override
    public List<SpaceSizeAnalyzeResponse> getSpaceSizeAnalyze(SpaceSizeAnalyzeRequest spaceSizeAnalyzeRequest, HttpServletRequest request) {
    // 参数校验：如果请求参数为空，则抛出参数错误异常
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
    /**
     * 获取空间用户分析数据
     * @param spaceUserAnalyzeRequest 包含用户分析请求参数的对象
     * @param request HTTP请求对象，用于获取用户信息和权限验证
     * @return 返回空间用户分析响应列表，包含不同时间维度的统计数据
     */
    public List<SpaceUserAnalyzeResponse> getSpaceUserAnalyze(SpaceUserAnalyzeRequest spaceUserAnalyzeRequest, HttpServletRequest request) {
        // 参数校验：如果请求参数为空，则抛出参数错误异常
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
