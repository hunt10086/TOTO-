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
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/spaceUser")
@Slf4j
public class SpaceUserController {

    @Resource
    private SpaceUserService spaceUserService;

    @Resource
    private SpaceMapper spaceMapper;

    @Resource
    private UserService userService;

    @PostMapping("/add")
    public BaseResponse<Boolean> addUserToSpace(@RequestBody SpaceUserAddRequest spaceUserAddRequest, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user==null, ErrorCode.NOT_LOGIN_ERROR);
        return ResultUtils.success(spaceUserService.addUserToSpace(spaceUserAddRequest, user));
    }

    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteUserFromSpace(@RequestBody SpaceUserDeleteRequest spaceUserDeleteRequest, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user==null, ErrorCode.NOT_LOGIN_ERROR);
        return ResultUtils.success(spaceUserService.deleteUserFromSpace(spaceUserDeleteRequest, user));
    }

    @PostMapping("/update")
    public BaseResponse<Boolean> updateUserRole(@RequestBody SpaceUserUpdateRequest spaceUserUpdateRequest, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user==null, ErrorCode.NOT_LOGIN_ERROR);
        return ResultUtils.success(spaceUserService.updateUserSpaceRole(spaceUserUpdateRequest, user));
    }

    @PostMapping("/list")
    public BaseResponse<List<SpaceUserVO>> getSpaceUserList(@RequestBody SpaceUserQueryRequest spaceUserQueryRequest, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user==null, ErrorCode.NOT_LOGIN_ERROR);
        return ResultUtils.success(spaceUserService.getSpaceUserList(spaceUserQueryRequest, user));
    }

    @GetMapping("/canEdit")
    public BaseResponse<Boolean> canEdit(@RequestParam Long userId, @RequestParam Long spaceId, HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user==null, ErrorCode.NOT_LOGIN_ERROR);
        return ResultUtils.success(spaceUserService.canEdit(userId, spaceId));
    }


}
