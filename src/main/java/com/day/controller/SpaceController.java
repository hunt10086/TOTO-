package com.day.controller;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.day.Enum.SpaceLevelEnum;
import com.day.annotion.AuthCheck;
import com.day.common.BaseResponse;
import com.day.common.ResultUtils;
import com.day.constant.UserConstant;
import com.day.domain.Picture;
import com.day.domain.Space;
import com.day.domain.User;
import com.day.domain.request.space.*;
import com.day.domain.vo.SpaceVO;
import com.day.exception.BusinessException;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.mapper.SpaceMapper;
import com.day.service.PictureService;
import com.day.service.SpaceService;
import com.day.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @Author daylight
 * @Date 2025/8/4 17:13
 */
@RestController
@RequestMapping("/space")
@Slf4j
public class SpaceController {

    @Resource
    private SpaceService spaceService;

    @Resource
    private UserService userService;

    @Resource
    private SpaceMapper spaceMapper;

    /**
     * 创建空间
     *
     * @param spaceAddRequest 空间创建请求
     * @param request         HTTP请求对象
     * @return 创建是否成功
     */
    @PostMapping("/create")
    public BaseResponse<Boolean> createSpace(@RequestBody SpaceAddRequest spaceAddRequest, HttpServletRequest request) {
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
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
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
     * @param request             HTTP请求对象
     * @param spaceQueryRequest   空间查询请求
     * @return 空间视图对象列表
     */
    @PostMapping("/search")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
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
    @GetMapping("/get/one")
    public BaseResponse<SpaceVO> getOne(Long id, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
        Space space = spaceMapper.selectOne(new QueryWrapper<Space>().eq("user_id", id));
        if (space == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return ResultUtils.success(SpaceVO.objToVo(space));
    }

    /**
     * 根据空间ID获取空间详情
     *
     * @param id      空间ID
     * @param request HTTP请求对象
     * @return 空间视图对象
     */
    @GetMapping("/search/one")
    public BaseResponse<SpaceVO> searchOne(Long id, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
        Space space = spaceMapper.selectOne(new QueryWrapper<Space>().eq("id", id));
        if (!Objects.equals(space.getUserId(), user.getId()) && !Objects.equals(user.getUserRole(), UserConstant.ADMIN_ROLE)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        return ResultUtils.success(SpaceVO.objToVo(space));
    }

}
