package com.day.controller;


import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.day.annotion.AuthCheck;
import com.day.common.BaseResponse;
import com.day.common.ResultUtils;
import com.day.constant.UserConstant;
import com.day.domain.User;
import com.day.domain.request.user.SearchText;
import com.day.domain.request.user.UserLoginRequest;
import com.day.domain.request.user.UserRegisterRequest;
import com.day.domain.vo.UserVo;
import com.day.exception.BusinessException;
import com.day.exception.ErrorCode;
import com.day.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.day.constant.UserConstant.*;

/**
 * @Author daylight
 * @Date 2025/7/25 16:20
 */
@RestController
@RequestMapping("user")
public class UserController {

    @Resource
    private UserService userService;

    @PostMapping("/login")
    public BaseResponse<UserVo> userLogin(@RequestBody UserLoginRequest userLoginRequest, HttpServletRequest request) {
        String account = userLoginRequest.getUserAccount();
        String password = userLoginRequest.getUserPassword();
        if(StringUtils.isEmpty(account)||StringUtils.isEmpty(password)) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR,"请求为空");
        }
        UserVo user = userService.userLogin(account, password, request);
        if(user==null) {
            return ResultUtils.error(ErrorCode.OPERATION_ERROR,"登录失败");
        }else{
            return ResultUtils.success(user);
        }
    }

    @PostMapping("/register")
    public BaseResponse<Boolean> userRegister(@RequestBody UserRegisterRequest userRegisterRequest) {
        if(userRegisterRequest ==null) {
            return ResultUtils.error(ErrorCode.OPERATION_ERROR,"参数不完整");
        }
        long l = userService.userRegister
                (userRegisterRequest.getUserAccount(), userRegisterRequest.getUserPassword(), userRegisterRequest.getCheckPassword());
        if(l==0) {
            return ResultUtils.success(true);
        }else{
            return ResultUtils.error(ErrorCode.OPERATION_ERROR,"注册失败");
        }
    }

    @PostMapping("/update")
    public BaseResponse<UserVo> userUpdate(@RequestBody UserVo userVo) {
        if(userVo==null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR,"修改参数为空");
        }
        User user = new User();
        BeanUtils.copyProperties(userVo, user);
        boolean b = userService.userUpdate(user);
        if(b) {
            return ResultUtils.success(userVo);
        }else{
            return ResultUtils.error(ErrorCode.OPERATION_ERROR,"更新失败");
        }
    }

    @GetMapping("/logout")
    public BaseResponse<Boolean> logout(HttpServletRequest request) {
        User loginUser=(User) request.getSession().getAttribute(USER_LOGIN_STATE);
        if(loginUser==null||loginUser.getId()==null){
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR,"未登录");
        }
        Boolean b = userService.userLogout(request);
        if(b) {
            return ResultUtils.success(true);
        }else{
            return ResultUtils.error(ErrorCode.OPERATION_ERROR,"注销登录失败");
        }
    }

    @GetMapping("/current")
    public BaseResponse<User> current(HttpServletRequest request) {
        User loginUser =(User) request.getSession().getAttribute(USER_LOGIN_STATE);
        if(loginUser==null||loginUser.getId()==null){
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR,"未登录");
        }
        User currentUser = userService.getCurrentUser(request);
        if(currentUser==null) {
            return ResultUtils.error(ErrorCode.OPERATION_ERROR,"获取失败");
        }else{
            return ResultUtils.success(currentUser);
        }
    }

    @AuthCheck(mustRole = ADMIN_ROLE)
    @PostMapping("/search")
    public BaseResponse<List<UserVo>> search(HttpServletRequest request,@RequestBody SearchText searchText) {
        User loginUser =(User) request.getSession().getAttribute(USER_LOGIN_STATE);
        if(loginUser==null||loginUser.getId()==null){
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR,"未登录");
        }
        List<UserVo> list=userService.searchUsers(searchText);
        return ResultUtils.success(list);
    }

    @AuthCheck(mustRole = ADMIN_ROLE)
    @GetMapping("/deleteUser")
    public BaseResponse<Boolean> deleteUser(HttpServletRequest request,Long userId) {
        User loginUser =(User) request.getSession().getAttribute(USER_LOGIN_STATE);
        if(loginUser==null||loginUser.getId()==null){
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR,"未登录");
        }
        boolean b = userService.removeById(userId);
        if(b) {
            return ResultUtils.success(true);
        }else{
            return ResultUtils.error(ErrorCode.OPERATION_ERROR,"删除失败");
        }
    }

    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @GetMapping("getUserList")
    public BaseResponse<List<UserVo>> getUserList(HttpServletRequest request,int current,int pageSize) {
        if(current<=0||pageSize<=0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser =(User) request.getSession().getAttribute(USER_LOGIN_STATE);
        if(loginUser==null||loginUser.getId()==null){
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR,"未登录");
        }
        List<UserVo> list = userService.getUserList(request,current,pageSize);
        return ResultUtils.success(list);
    }


}
