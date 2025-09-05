package com.day.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.day.annotion.AuthCheck;
import com.day.common.BaseResponse;
import com.day.common.ResultUtils;
import com.day.domain.User;
import com.day.domain.UserVipInfo;
import com.day.domain.request.vip.VipCodeUseRequest;
import com.day.domain.vo.VipInfoVO;
import com.day.domain.vo.VipUserInfoVO;
import com.day.exception.BusinessException;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.service.UserService;
import com.day.service.UserVipInfoService;
import com.day.service.VipRedemptionCodesService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.day.constant.UserConstant.ADMIN_ROLE;
import static com.day.constant.VipConstant.VIP_STATUS_NO;

@RestController
@RequestMapping("/vip")
//@Tag(name = "VIP管理", description = "VIP相关接口")
public class VipController {

    @Resource
    private UserService userService;

    @Resource
    private VipRedemptionCodesService vipRedemptionCodesService;

    @Resource
    private UserVipInfoService userVipInfoService;


    @PostMapping("/code/generate")
    @Operation(summary = "生成VIP兑换码", description = "管理员生成VIP兑换码")
    public BaseResponse<Boolean> generatingCode(HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);
        return ResultUtils.success(vipRedemptionCodesService.addCode(user));
    }

    @PostMapping("/code/use")
    @Operation(summary = "使用VIP兑换码", description = "用户使用VIP兑换码开通或延长VIP")
    public BaseResponse<Boolean> useCode(@RequestBody VipCodeUseRequest request, HttpServletRequest httpRequest) {
        if (request == null || request.getCode() == null || request.getCode().trim().isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "兑换码不能为空");
        }

        User user = userService.getCurrentUser(httpRequest);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);

        boolean result = vipRedemptionCodesService.useCode(request.getCode().trim(), user);
        return ResultUtils.success(result);
    }

    @AuthCheck(mustRole = ADMIN_ROLE)
    @GetMapping("/get/code")
    @Operation(summary = "获取VIP兑换码", description = "管理员获取VIP兑换码")
    public BaseResponse<String> getVipCode(HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);
        return ResultUtils.success(vipRedemptionCodesService.getCodes(user).getVipCode());
    }

    @GetMapping("/info")
    @Operation(summary = "获取用户VIP信息", description = "获取当前用户的VIP信息")
    public BaseResponse<VipInfoVO> getVipInfo(HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);

        QueryWrapper<UserVipInfo> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", user.getId());
        UserVipInfo userVipInfo = userVipInfoService.getOne(queryWrapper);

        if (userVipInfo == null) {
            // 用户没有VIP信息，返回默认信息
            userVipInfo = new UserVipInfo();
            userVipInfo.setUserId(user.getId());
            userVipInfo.setIsVip(VIP_STATUS_NO);
            userVipInfo.setVipLevel(0);
        }

        VipInfoVO vipInfoVO = VipInfoVO.objToVo(userVipInfo);
        return ResultUtils.success(vipInfoVO);
    }

    @GetMapping("/status")
    @Operation(summary = "检查VIP状态", description = "检查当前用户是否为有效VIP")
    public BaseResponse<Boolean> checkVipStatus(HttpServletRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        boolean isValidVip = vipRedemptionCodesService.checkVipStatus(request);
        return ResultUtils.success(isValidVip);
    }

    @GetMapping("/update")
    @Operation(summary = "更新VIP状态", description = "更新VIP状态")
    public BaseResponse<Boolean> updateVipStatus(HttpServletRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        boolean isValidVip = vipRedemptionCodesService.checkVipTime(request);
        return ResultUtils.success(isValidVip);
    }

    @GetMapping("/users/all")
    @Operation(summary = "获取所有VIP用户信息", description = "管理员获取所有VIP用户信息")
    public BaseResponse<List<VipUserInfoVO>> getAllVipUsers(HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);
        
        // 检查管理员权限
        if (!ADMIN_ROLE.equals(user.getUserRole())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "仅管理员可查看所有VIP用户信息");
        }
        
        List<VipUserInfoVO> vipUsers = userVipInfoService.getAllVipUsers();
        return ResultUtils.success(vipUsers);
    }

    @GetMapping("/users/valid")
    @Operation(summary = "获取有效VIP用户信息", description = "管理员获取有效VIP用户信息（未过期）")
    public BaseResponse<List<VipUserInfoVO>> getValidVipUsers(HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);
        
        // 检查管理员权限
        if (!ADMIN_ROLE.equals(user.getUserRole())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "仅管理员可查看VIP用户信息");
        }
        
        List<VipUserInfoVO> validVipUsers = userVipInfoService.getValidVipUsers();
        return ResultUtils.success(validVipUsers);
    }

}
