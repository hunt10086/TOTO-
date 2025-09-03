package com.day.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 
 * @TableName vip_redemption_codes
 */
@TableName(value ="vip_redemption_codes")
@Data
public class VipRedemptionCodes {
    /**
     * id
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 兑换码
     */
    private String vipCode;

    /**
     * 是否使用
     */
    private Integer isUsed;

    /**
     * 使用的用户
     */
    private Long userId;
}