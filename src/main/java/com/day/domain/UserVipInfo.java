package com.day.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 用户VIP信息
 * @TableName user_vip_info
 */
@TableName(value ="user_vip_info")
@Data
public class UserVipInfo {
    /**
     * id
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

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
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 是否删除
     */
    private Integer isDelete;
}