package com.day.domain.request.user;

import lombok.Data;

/**
 * @Author daylight
 * @Date 2025/7/26 11:49
 */
@Data
public class UserRegisterRequest {
    /**
     * 账号
     */
    private String userAccount;

    /**
     * 密码
     */
    private String userPassword;

    /**
     * 确认密码
     */
    private String checkPassword;
}
