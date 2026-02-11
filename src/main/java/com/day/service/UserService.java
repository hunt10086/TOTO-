package com.day.service;

import com.day.domain.User;
import com.baomidou.mybatisplus.extension.service.IService;
import com.day.domain.request.user.SearchText;
import com.day.domain.vo.UserVo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

/**
 * @author 666
 * @description 针对表【user(用户)】的数据库操作Service
 * @createDate 2025-07-26 11:26:22
 */
public interface UserService extends IService<User> {

    /**
     * 获取当前登录用户信息
     *
     * @param request HTTP请求对象
     * @return 当前登录用户信息
     */
    User getCurrentUser(HttpServletRequest request);

    /**
     * 用户注册
     *
     * @param userAccount   用户账号
     * @param password      密码
     * @param checkPassword 确认密码
     * @param email         邮箱
     * @return 注册结果（0表示成功）
     */
    long userRegister(String userAccount, String password, String checkPassword, String email);

    /**
     * 用户登录
     *
     * @param userAccount 用户账号
     * @param password    密码
     * @param request     HTTP请求对象
     * @return 用户视图对象（脱敏后的用户信息）
     */
    UserVo userLogin(String userAccount, String password, HttpServletRequest request);

    /**
     * 更新用户信息
     *
     * @param user 用户对象
     * @return 更新是否成功
     */
    boolean userUpdate(User user);

    /**
     * 用户登出
     *
     * @param request HTTP请求对象
     * @return 登出是否成功
     */
    Boolean userLogout(HttpServletRequest request, HttpServletResponse response);

    /**
     * 将用户对象转换为用户视图对象（脱敏）
     *
     * @param user 用户对象
     * @return 用户视图对象
     */
    UserVo transform(User user);

    /**
     * 获取用户列表（仅管理员可访问）
     *
     * @param request  HTTP请求对象
     * @param count    当前页码
     * @param pageSize 每页大小
     * @return 用户视图对象列表
     */
    List<UserVo> getUserList(HttpServletRequest request, int count, int pageSize);

    boolean checkEmail(String email);

    /**
     * 搜索用户
     *
     * @param searchText 搜索条件（包含用户账号、用户名等）
     * @return 匹配的用户视图对象列表
     */
    List<UserVo> searchUsers(SearchText searchText);
}
