package com.day.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.day.domain.User;
import com.day.domain.request.user.SearchText;
import com.day.domain.vo.UserVo;
import com.day.exception.BusinessException;
import com.day.exception.ErrorCode;
import com.day.mapper.UserMapper;
import com.day.service.UserService;
import com.day.utlis.MD5Utils;
import com.day.utlis.RegexUtils;
import jakarta.annotation.Resource;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;

import static com.day.constant.UserConstant.USER_LOGIN_STATE;

/**
 * @author 666
 * @description 针对表【user(用户)】的数据库操作Service实现
 * @createDate 2025-07-26 11:26:22
 */
@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
        implements UserService {


    @Resource
    private UserMapper userMapper;


    private static final String SALT = "Dying";



    /**
     * 获取当前登录用户信息
     *
     * @param request HTTP请求对象
     * @return 当前登录用户信息
     */
    @Override
    public User getCurrentUser(HttpServletRequest request) {
        User loginUser = (User) request.getSession().getAttribute(USER_LOGIN_STATE);
        if (loginUser == null || loginUser.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "未登录");
        }
        Long userId = loginUser.getId();
        return userMapper.selectById(userId);
    }

    /**
     * 用户注册
     *
     * @param userAccount   用户账号
     * @param password      密码
     * @param checkPassword 确认密码
     * @return 注册结果（0表示成功）
     */
    @Override
    public long userRegister(String userAccount, String password, String checkPassword, String email) {
        //账号密码不能为空
        if (StringUtils.isBlank(userAccount) || StringUtils.isBlank(password)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号密码为空");
        }
        if (StringUtils.isBlank(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "第二次输入密码为空");
        }
        if(StringUtils.isBlank(email)){
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"邮箱");
        }
        if(!RegexUtils.isEmailInvalid(email)){
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"邮箱格式错误");
        }
        //账号大于四位
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号长度小于4");
        }
        //密码不小于八位
        if (password.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码不小于八位");
        }
        //账号名，邮箱不能重复
        User one = this.lambdaQuery().eq(User::getUserAccount, userAccount).one();
        if (one != null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号名被注册");
        }
        User two = this.lambdaQuery().eq(User::getEmail, email).one();
        if (two != null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "该邮箱已注册");
        }
        //不允许出现特殊字符
        String regEx = "\\pP|\\pS|\\s+";
        String str = Pattern.compile(regEx).matcher(userAccount).replaceAll("").trim();
        if (!userAccount.equals(str)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "不允许出现特殊字符");
        }

        if (!checkPassword.equals(password)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次密码不相同");
        }

        String newPassword = MD5Utils.string2MD5(SALT + password + SALT);
        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(newPassword);
        user.setEmail(email);
        user.setCreateTime(new Date());
        user.setUpdateTime(new Date());
        user.setEditTime(new Date());

        userMapper.insert(user);
        log.info("用户创建成功");

        return 0;
    }

    /**
     * 用户登录
     *
     * @param userAccount 用户账号
     * @param password    密码
     * @param request     HTTP请求对象
     * @return 用户视图对象（脱敏后的用户信息）
     */
    @Override
    public UserVo userLogin(String userAccount, String password, HttpServletRequest request) {
        //账号密码不能为空
        if (StringUtils.isBlank(userAccount) || StringUtils.isBlank(password)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号密码为空");
        }
        //账号大于四位z
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号大于四位");
        }
        //密码不小于八位
        if (password.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码小于八位");
        }
        //不允许出现特殊字符
        String regEx = "\\pP|\\pS|\\s+";
        String str = Pattern.compile(regEx).matcher(userAccount).replaceAll("").trim();
        if (!userAccount.equals(str)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "不允许出现特殊字符");
        }
        //检验用户是否存在
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_account", userAccount).eq("user_password", MD5Utils.string2MD5(SALT + password + SALT));
        User user = userMapper.selectOne(queryWrapper);
        if (user == null) {
            log.info("用户或密码错误");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户或密码错误");
        }
        ;
        //用户脱敏
        UserVo userVo = new UserVo();
        BeanUtils.copyProperties(user, userVo);
        // 记录用户登录态
        request.getSession().setAttribute(USER_LOGIN_STATE, user);

        return userVo;
    }

    /**
     * 更新用户信息
     *
     * @param user 用户对象
     * @return 更新是否成功
     */
    @Override
    public boolean userUpdate(User user) {
        if (user == null) {
            return false;
        }
        userMapper.updateById(user);
        return true;
    }

    /**
     * 用户登出
     *
     * @param request HTTP请求对象
     * @return 登出是否成功
     */
    @Override
    public Boolean userLogout(HttpServletRequest request, HttpServletResponse response) {
        if (request == null) {
            return false;
        }
        // 移除登录态
        request.getSession().invalidate();
        // 清除 JSESSIONID cookie
        Cookie cookie = new Cookie("JSESSIONID", null);
        cookie.setMaxAge(0);  // 设置为0秒过期
        cookie.setPath("/");   // 设置cookie路径，以确保所有路径下都能清除
        response.addCookie(cookie);  // 将清除的cookie返回给浏览器
        return true;
    }

    /**
     * 将用户对象转换为用户视图对象（脱敏）
     *
     * @param user 用户对象
     * @return 用户视图对象
     */
    @Override
    public UserVo transform(User user) {
        UserVo userVo = new UserVo();
        BeanUtils.copyProperties(user, userVo);
        return userVo;
    }

    /**
     * 获取用户列表（仅管理员可访问）
     *
     * @param request  HTTP请求对象
     * @param count    当前页码
     * @param pageSize 每页大小
     * @return 用户视图对象列表
     */
    @Override
    public List<UserVo> getUserList(HttpServletRequest request, int count, int pageSize) {
        User user = getCurrentUser(request);
        if (!"admin".equals(user.getUserRole())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        Page<User> page = new Page<>(count, pageSize);
        List<User> users = userMapper.selectList(page, queryWrapper);
        List<UserVo> userVoList = new ArrayList<>();
        users.stream().map(this::transform).forEach(userVoList::add);
        return userVoList;
    }

    @Override
    public boolean checkEmail(String email){
        if(StringUtils.isBlank(email)){
            return false;
        }
        if(!RegexUtils.isEmailInvalid(email)){
            return false;
        }
        return true;
    }

    /**
     * 搜索用户
     *
     * @param searchText 搜索条件（包含用户账号、用户名等）
     * @return 匹配的用户视图对象列表
     */
    @Override
    public List<UserVo> searchUsers(SearchText searchText) {
        String userAccount = searchText.getUserAccount();
        String userName = searchText.getUserName();
        int count = searchText.getCurrent();
        int pageSize = searchText.getPageSize();
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        if (StringUtils.isNotBlank(searchText.getUserAccount())) {
            queryWrapper.eq("user_account", userAccount);
        }
        if (StringUtils.isNotBlank(userName)) {
            queryWrapper.like("user_name", userName);
        }
        Page<User> page = new Page<>(count, pageSize);
        List<User> users = userMapper.selectList(page, queryWrapper);
        List<UserVo> userVoList = new ArrayList<>();
        users.stream().map(this::transform).forEach(userVoList::add);
        return userVoList;
    }

}




