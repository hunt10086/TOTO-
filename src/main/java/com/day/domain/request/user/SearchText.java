package com.day.domain.request.user;

import lombok.Data;

/**
 * @Author daylight
 * @Date 2025/7/28 14:43
 */
@Data
public class SearchText {


    /**
     * 账号
     */
    private String userAccount;

    /**
     * 用户昵称
     */
    private String userName;

    /**
     *
     * 分页参数
     */

    private int current;

    private int pageSize;
}
