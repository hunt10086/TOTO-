package com.day.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.day.Enum.SpaceLevelEnum;
import com.day.Enum.SpaceTypeEnum;
import com.day.annotion.AuthCheck;
import com.day.common.BaseResponse;
import com.day.common.ResultUtils;
import com.day.domain.Space;
import com.day.domain.SpaceUser;
import com.day.domain.User;
import com.day.domain.request.space.*;
import com.day.domain.vo.SpaceVO;
import com.day.exception.BusinessException;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.mapper.SpaceMapper;
import com.day.mapper.SpaceUserMapper;
import com.day.service.SpaceService;
import com.day.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.day.constant.UserConstant.ADMIN_ROLE;

/**
 * @Author daylight
 * @Date 2025/8/4 17:13
 */
@RestController
@RequestMapping("/space")
//@Tag(name = "空间管理", description = "空间相关接口")
@Slf4j
public class SpaceController {

    @Resource
    private SpaceService spaceService;

    @Resource
    private UserService userService;

    @Resource
    private SpaceMapper spaceMapper;

    @Resource
    private SpaceUserMapper spaceUserMapper;

    /**
     * 创建空间
     *
     * @param spaceAddRequest 空间创建请求
     * @param request         HTTP请求对象
     * @return 创建是否成功
     */
    @PostMapping("/create")
    @Operation(summary = "创建空间", description = "用户创建新的空间")
    public BaseResponse<Boolean> createSpace(@RequestBody SpaceAddRequest spaceAddRequest, HttpServletRequest request) throws InterruptedException {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);
        boolean space = spaceService.createSpace(spaceAddRequest, user);
        if (!space) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return ResultUtils.success(space);
    }

    /**
     * 管理员更新空间
     *
     * @param spaceUpdateRequest 空间更新请求
     * @param request            HTTP请求对象
     * @return 更新是否成功
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = ADMIN_ROLE)
    @Operation(summary = "更新空间", description = "管理员更新空间信息")
    public BaseResponse<Boolean> updateSpace(@RequestBody SpaceUpdateRequest spaceUpdateRequest, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);
        boolean space = spaceService.updateSpace(spaceUpdateRequest, user);
        if (!space) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return ResultUtils.success(space);
    }

    /**
     * 用户编辑空间
     *
     * @param spaceEditRequest 空间编辑请求
     * @param request          HTTP请求对象
     * @return 编辑是否成功
     */
    @PostMapping("/edit")
    @Operation(summary = "编辑空间", description = "用户编辑自己的空间信息")
    public BaseResponse<Boolean> editSpace(@RequestBody SpaceEditRequest spaceEditRequest, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);
        boolean space = spaceService.editSpace(spaceEditRequest, user);
        if (!space) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return ResultUtils.success(space);
    }

    /**
     * 删除空间
     *
     * @param spaceId 空间ID
     * @param request HTTP请求对象
     * @return 删除是否成功
     */
    @GetMapping("/delete")
    @Operation(summary = "删除空间", description = "删除指定的空间")
    public BaseResponse<Boolean> deleteSpace(Long spaceId, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);
        return ResultUtils.success(spaceService.deleteSpace(spaceId, user));
    }

    /**
     * 获取空间级别列表
     *
     * @return 空间级别列表
     */
    @GetMapping("/list/level")
    @Operation(summary = "获取空间级别列表", description = "获取所有可用的空间级别")
    public BaseResponse<List<SpaceLevel>> listSpaceLevel() {
        List<SpaceLevel> spaceLevelList = Arrays.stream(SpaceLevelEnum.values()) // 获取所有枚举
                .map(spaceLevelEnum -> new SpaceLevel(
                        spaceLevelEnum.getValue(),
                        spaceLevelEnum.getText(),
                        spaceLevelEnum.getMaxCount(),
                        spaceLevelEnum.getMaxSize()))
                .collect(Collectors.toList());
        return ResultUtils.success(spaceLevelList);
    }

    /**
     * 管理员搜索空间
     *
     * @param request           HTTP请求对象
     * @param spaceQueryRequest 空间查询请求
     * @return 空间视图对象列表
     */
    @PostMapping("/search")
    @AuthCheck(mustRole = ADMIN_ROLE)
    @Operation(summary = "搜索空间", description = "管理员分页搜索空间")
    public BaseResponse<List<SpaceVO>> listSpace(HttpServletRequest request, @RequestBody SpaceQueryRequest spaceQueryRequest) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);
        int current = spaceQueryRequest.getCurrent();
        int pageSize = spaceQueryRequest.getPageSize();
        List<SpaceVO> list = new ArrayList<>();
        if (current <= 0 || pageSize <= 0 || pageSize > 36) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "页面参数错误");
        }
        QueryWrapper<Space> queryWrapper = spaceService.getQueryWrapper(spaceQueryRequest);
        Page<Space> page = new Page<>(current, pageSize);
        spaceMapper.selectList(page, queryWrapper).stream().map(SpaceVO::objToVo).forEach(list::add);
        return ResultUtils.success(list);
    }

    /**
     * 根据用户ID获取空间
     *
     * @param id      用户ID
     * @param request HTTP请求对象
     * @return 空间视图对象
     */
    @GetMapping("/get/private")
    @Operation(summary = "获取私有空间", description = "根据用户ID获取私有空间")
    public BaseResponse<SpaceVO> getPrivateSpace(Long id, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
        Space space = spaceMapper.selectOne(new QueryWrapper<Space>().eq("user_id", id)
                .eq("space_type", SpaceTypeEnum.PRIVATE.getValue()));
        if (space == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return ResultUtils.success(SpaceVO.objToVo(space));
    }

    @GetMapping("/get/team")
    @Operation(summary = "获取团队空间", description = "获取当前用户所属的团队空间列表")
    public BaseResponse<List<SpaceVO>> getTeamSpace(HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);

        return ResultUtils.success(
                spaceMapper.selectList(new QueryWrapper<Space>().
                                in("id", spaceUserMapper.selectList(new QueryWrapper<SpaceUser>()
                                                .eq("user_id", user.getId()))
                                        .stream()
                                        .map(SpaceUser::getSpaceId)
                                        .collect(Collectors.toList())))
                        .stream()
                        .map(SpaceVO::objToVo)
                        .collect(Collectors.toList()));
    }

    /**
     * 根据空间ID获取空间详情
     *
     * @param id      空间ID
     * @param request HTTP请求对象
     * @return 空间视图对象
     */
    @GetMapping("/search/private")
    @Operation(summary = "搜索私有空间", description = "根据空间ID搜索私有空间详情")
    public BaseResponse<SpaceVO> searchPrivate(Long id, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
        Space space = spaceMapper.selectOne(new QueryWrapper<Space>().eq("id", id));
        if (space != null && space.getSpaceType().equals(SpaceTypeEnum.PRIVATE.getValue())
                && !Objects.equals(space.getUserId(), user.getId()) && !Objects.equals(user.getUserRole(), ADMIN_ROLE)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        return ResultUtils.success(SpaceVO.objToVo(space));
    }


    /**
     * 根据团队ID搜索团队信息
     *
     * @param id      团队ID
     * @param request HTTP请求对象，用于获取当前用户信息
     * @return BaseResponse<SpaceVO> 返回团队信息的视图对象
     */
    @GetMapping("/search/team")
    @Operation(summary = "搜索团队空间", description = "根据团队ID搜索团队空间详情")
    public BaseResponse<SpaceVO> searchTeam(Long id, HttpServletRequest request) {
        // 获取当前用户信息
        User user = userService.getCurrentUser(request);
        // 校验用户是否存在，如果不存在则抛出参数错误异常
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);
        // 校验团队ID是否存在，如果不存在则抛出参数错误异常
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
        // 根据ID查询空间信息
        Space space = spaceMapper.selectOne(new QueryWrapper<Space>().eq("id", id));
        // 判断空间类型是否为团队
        if (!space.getSpaceType().equals(SpaceTypeEnum.TEAM.getValue())) {
            // 如果不是团队类型，检查用户是否有权限访问
            // 用户必须是管理员或者是空间的创建者才能访问
            if (!user.getUserRole().equals(ADMIN_ROLE) && !space.getUserId().equals(user.getId())) {
                // 如果没有权限，抛出无权限访问异常
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
            }
        } else {
            // 如果是团队类型，检查用户是否是该团队成员
            // 用户必须是管理员或者是团队成员才能访问
            if (!user.getUserRole().equals(ADMIN_ROLE)
                    && !spaceUserMapper.exists(new QueryWrapper<SpaceUser>().eq("user_id", user.getId()).eq("space_id", id))) {
                // 如果不是团队成员且不是管理员，抛出无权限访问异常
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
            }
        }
        // 将空间对象转换为视图对象并返回成功结果
        return ResultUtils.success(SpaceVO.objToVo(space));
    }

}
