package com.day.controller;

import com.day.common.BaseResponse;
import com.day.common.ResultUtils;
import com.day.domain.User;
import com.day.domain.request.spaceuser.SpaceUserAddRequest;
import com.day.domain.request.spaceuser.SpaceUserDeleteRequest;
import com.day.domain.request.spaceuser.SpaceUserQueryRequest;
import com.day.domain.request.spaceuser.SpaceUserUpdateRequest;
import com.day.domain.vo.SpaceUserVO;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.mapper.SpaceMapper;
import com.day.service.SpaceUserService;
import com.day.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/spaceUser")
//@Tag(name = "空间用户管理", description = "空间用户相关接口")
@Slf4j
public class SpaceUserController {

    @Resource
    private SpaceUserService spaceUserService;

    @Resource
    private SpaceMapper spaceMapper;

    @Resource
    private UserService userService;

    @PostMapping("/add")
    @Operation(summary = "添加用户到空间", description = "将用户添加到指定空间")
    public BaseResponse<Boolean> addUserToSpace(@RequestBody SpaceUserAddRequest spaceUserAddRequest, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user==null, ErrorCode.NOT_LOGIN_ERROR);
        return ResultUtils.success(spaceUserService.addUserToSpace(spaceUserAddRequest, user));
    }

    @PostMapping("/delete")
    @Operation(summary = "从空间移除用户", description = "将用户从指定空间中移除")
    public BaseResponse<Boolean> deleteUserFromSpace(@RequestBody SpaceUserDeleteRequest spaceUserDeleteRequest, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user==null, ErrorCode.NOT_LOGIN_ERROR);
        return ResultUtils.success(spaceUserService.deleteUserFromSpace(spaceUserDeleteRequest, user));
    }

    @PostMapping("/update")
    @Operation(summary = "更新用户角色", description = "更新用户在空间中的角色权限")
    public BaseResponse<Boolean> updateUserRole(@RequestBody SpaceUserUpdateRequest spaceUserUpdateRequest, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user==null, ErrorCode.NOT_LOGIN_ERROR);
        return ResultUtils.success(spaceUserService.updateUserSpaceRole(spaceUserUpdateRequest, user));
    }

    @PostMapping("/list")
    @Operation(summary = "获取空间用户列表", description = "获取指定空间的用户列表")
    public BaseResponse<List<SpaceUserVO>> getSpaceUserList(@RequestBody SpaceUserQueryRequest spaceUserQueryRequest, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user==null, ErrorCode.NOT_LOGIN_ERROR);
        return ResultUtils.success(spaceUserService.getSpaceUserList(spaceUserQueryRequest, user));
    }

    @GetMapping("/canEdit")
    @Operation(summary = "检查编辑权限", description = "检查用户是否有编辑指定空间的权限")
    public BaseResponse<Boolean> canEdit(@RequestParam Long userId, @RequestParam Long spaceId, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user==null, ErrorCode.NOT_LOGIN_ERROR);
        return ResultUtils.success(spaceUserService.canEdit(userId, spaceId));
    }


}
