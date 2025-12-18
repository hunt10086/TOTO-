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
import com.day.exception.ThrowUtils;
import com.day.service.UserService;
import com.day.service.impl.emailServiceImpl;
import com.day.utlis.MD5Utils;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.mail.MessagingException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.io.UnsupportedEncodingException;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.day.constant.RedisConstant.FORGET_PASSWORD;
import static com.day.constant.UserConstant.*;

/**
 * @Author daylight
 * @Date 2025/7/25 16:20
 */
@RestController
@RequestMapping("user")
//@Tag(name = "用户管理", description = "用户相关接口")
public class UserController {

    @Resource
    private UserService userService;

    @Resource
    private emailServiceImpl emailServiceImpl;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    private static final String SALT = "Dying";


    @Operation(summary = "发送验证码")
    @GetMapping("/sendCode")
    public BaseResponse<Long>sendCode(@RequestParam String email) throws MessagingException, UnsupportedEncodingException {
        boolean flag = userService.checkEmail(email);
        if(!flag) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"验证码发送失败");
        }
        String code=emailServiceImpl.sendEmailBackCode(email);
        stringRedisTemplate.opsForValue().set(USER_CHECK_CODE+email,code,5, TimeUnit.MINUTES);
        return ResultUtils.success(1L);
    }

    @Operation(summary = "发送找回密码验证码")
    @GetMapping("/sendCode/pa")
    public BaseResponse<Long>sendCodePa(@RequestParam String email) throws MessagingException, UnsupportedEncodingException {
        boolean flag = userService.checkEmail(email);
        if(!flag) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"验证码发送失败");
        }
        String code=emailServiceImpl.sendEmailToBackPassword(email);
        stringRedisTemplate.opsForValue().set(FORGET_PASSWORD+email,code,5, TimeUnit.MINUTES);
        return ResultUtils.success(1L);
    }

    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "用户账号密码登录")
    public BaseResponse<UserVo> userLogin(@RequestBody UserLoginRequest userLoginRequest, HttpServletRequest request, HttpServletResponse response) {
        String account = userLoginRequest.getUserAccount();
        String password = userLoginRequest.getUserPassword();
        Cookie cookie=new Cookie("JSESSIONID",request.getSession().getId());
        cookie.setPath("/");
        cookie.setMaxAge(7 * 24 * 60 * 60);
        response.addCookie(cookie);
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
    @Operation(summary = "用户注册", description = "用户账号注册")
    public BaseResponse<Boolean> userRegister(@RequestBody UserRegisterRequest userRegisterRequest) {
        if(userRegisterRequest ==null) {
            return ResultUtils.error(ErrorCode.OPERATION_ERROR,"参数不完整");
        }
        String email=userRegisterRequest.getEmail();
        String code=userRegisterRequest.getCode();
        if(!code.equals(stringRedisTemplate.opsForValue().get(USER_CHECK_CODE+email))){
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"验证码错误");
        }
        long l = userService.userRegister
                (userRegisterRequest.getUserAccount(), userRegisterRequest.getUserPassword(),
                        userRegisterRequest.getCheckPassword(), userRegisterRequest.getEmail());
        if(l==0) {
            return ResultUtils.success(true);
        }else{
            return ResultUtils.error(ErrorCode.OPERATION_ERROR,"注册失败");
        }
    }

    @PostMapping("/update")
    @Operation(summary = "更新用户信息", description = "更新用户个人信息")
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
    @Operation(summary = "用户登出", description = "用户退出登录")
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
    @Operation(summary = "获取当前用户", description = "获取当前登录用户信息")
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
    @Operation(summary = "搜索用户", description = "管理员搜索用户信息")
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
    @Operation(summary = "删除用户", description = "管理员删除用户")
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
    @Operation(summary = "获取用户列表", description = "管理员分页获取用户列表")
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

    @PostMapping("/forgetPassword")
    @Operation(summary = "忘记密码", description = "忘记密码")
    public BaseResponse<Boolean> forgetPassword(@RequestBody UserRegisterRequest userRegisterRequest) {
        ThrowUtils.throwIf(userRegisterRequest==null, ErrorCode.PARAMS_ERROR,"参数为空");

        String userAccount = userRegisterRequest.getUserAccount();
        User user=userService.lambdaQuery().eq(User::getUserAccount, userAccount).one();
        if(user==null){
            throw new BusinessException(ErrorCode.OPERATION_ERROR,"用户不存在");
        }
        String email=user.getEmail();
        if(email==null){
            throw new BusinessException(ErrorCode.OPERATION_ERROR,"操作失败");
        }

        String code = userRegisterRequest.getCode();
        if(!code.equals(stringRedisTemplate.opsForValue().get(FORGET_PASSWORD+email))){
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"验证码错误");
        }

        String password = userRegisterRequest.getUserPassword();
        String checkPassword = userRegisterRequest.getCheckPassword();

        if (StringUtils.isBlank(password)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码为空");
        }
        if (StringUtils.isBlank(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "第二次输入密码为空");
        }
        //密码不小于八位
        if (password.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码不小于八位");
        }
        String newPassword = MD5Utils.string2MD5(SALT + password + SALT);
        user.setUserPassword(newPassword);
        return ResultUtils.success(userService.userUpdate(user));
    }


}
