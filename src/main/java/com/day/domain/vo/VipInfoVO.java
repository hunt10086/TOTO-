package com.day.domain.vo;

import com.day.domain.UserVipInfo;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.util.Date;

/**
 * VIP信息响应类
 */
@Data
public class VipInfoVO {
    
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
     * 是否已过期
     */
    private Boolean isExpired;

    /**
     * 剩余天数
     */
    private Long remainingDays;

    /**
     * 对象转封装类
     *
     * @param userVipInfo
     * @return
     */
    public static VipInfoVO objToVo(UserVipInfo userVipInfo) {
        if (userVipInfo == null) {
            return null;
        }
        VipInfoVO vipInfoVO = new VipInfoVO();
        BeanUtils.copyProperties(userVipInfo, vipInfoVO);
        
        // 计算是否过期和剩余天数
        Date now = new Date();
        if (userVipInfo.getExpireTime() != null) {
            vipInfoVO.setIsExpired(userVipInfo.getExpireTime().before(now));
            long diffInMillies = userVipInfo.getExpireTime().getTime() - now.getTime();
            long diffInDays = diffInMillies / (24 * 60 * 60 * 1000);
            vipInfoVO.setRemainingDays(Math.max(0, diffInDays));
        } else {
            vipInfoVO.setIsExpired(true);
            vipInfoVO.setRemainingDays(0L);
        }
        
        return vipInfoVO;
    }
}