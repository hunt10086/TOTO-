package com.day.service;

import com.day.domain.UserVipInfo;
import com.day.domain.vo.VipUserInfoVO;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author 666
* @description 针对表【user_vip_info(用户VIP信息)】的数据库操作Service
* @createDate 2025-09-03 12:09:57
*/
public interface UserVipInfoService extends IService<UserVipInfo> {

    /**
     * 获取所有VIP用户信息
     * @return VIP用户信息列表
     */
    List<VipUserInfoVO> getAllVipUsers();
    
    /**
     * 获取有效VIP用户信息（未过期）
     * @return 有效VIP用户信息列表
     */
    List<VipUserInfoVO> getValidVipUsers();
}
