package com.day.service;

import com.day.domain.User;
import com.baomidou.mybatisplus.extension.service.IService;
import com.day.domain.request.user.SearchText;
import com.day.domain.vo.UserVo;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
* @author 666
* @description 针对表【user(用户)】的数据库操作Service
* @createDate 2025-07-26 11:26:22
*/
public interface UserService extends IService<User> {

    User getCurrentUser(HttpServletRequest request);

    long userRegister(String userAccount, String password, String checkPassword);

    UserVo userLogin(String userAccount, String password, HttpServletRequest request);

    boolean userUpdate(User user);

    Boolean userLogout(HttpServletRequest request);

    UserVo transform(User user);

    List<UserVo> getUserList(HttpServletRequest request,int count,int pageSize);

    List<UserVo> searchUsers(SearchText searchText);
}
