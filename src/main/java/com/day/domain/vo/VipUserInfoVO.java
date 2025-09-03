package com.day.domain.vo;

import lombok.Data;

import java.util.Date;

/**
 * VIP用户详细信息响应类
 */
@Data
public class VipUserInfoVO {
    
    /**
     * 用户ID
     */
    private Long userId;
    
    /**
     * 用户账号
     */
    private String userAccount;
    
    /**
     * 用户昵称
     */
    private String userName;
    
    /**
     * 用户头像
     */
    private String userAvatar;
    
    /**
     * 是否是VIP：0-否，1-是
     */
    private Integer isVip;

    /**
     * VIP等级
     */
    private Integer vipLevel;

    /**
     * VIP开始时间
     */
    private Date startTime;

    /**
     * VIP过期时间
     */
    private Date expireTime;

    /**
     * 是否已过期
     */
    private Boolean isExpired;

    /**
     * 剩余天数
     */
    private Long remainingDays;
    
    /**
     * VIP信息创建时间
     */
    private Date createTime;
}