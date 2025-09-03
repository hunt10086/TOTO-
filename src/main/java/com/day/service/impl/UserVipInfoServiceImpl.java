package com.day.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.day.domain.User;
import com.day.domain.UserVipInfo;
import com.day.domain.vo.VipUserInfoVO;
import com.day.service.UserService;
import com.day.service.UserVipInfoService;
import com.day.mapper.UserVipInfoMapper;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static com.day.constant.VipConstant.VIP_STATUS_YES;

/**
* @author 666
* @description 针对表【user_vip_info(用户VIP信息)】的数据库操作Service实现
* @createDate 2025-09-03 12:09:57
*/
@Service
public class UserVipInfoServiceImpl extends ServiceImpl<UserVipInfoMapper, UserVipInfo>
    implements UserVipInfoService{

    @Resource
    private UserService userService;

    @Override
    public List<VipUserInfoVO> getAllVipUsers() {
        // 查询所有VIP用户信息
        QueryWrapper<UserVipInfo> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("is_vip", VIP_STATUS_YES);
        queryWrapper.orderByDesc("create_time");
        
        List<UserVipInfo> vipInfoList = this.list(queryWrapper);
        return convertToVipUserInfoVO(vipInfoList);
    }

    @Override
    public List<VipUserInfoVO> getValidVipUsers() {
        // 查询有效VIP用户信息（未过期）
        QueryWrapper<UserVipInfo> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("is_vip", VIP_STATUS_YES);
        queryWrapper.gt("expire_time", new Date()); // 过期时间大于当前时间
        queryWrapper.orderByDesc("create_time");
        
        List<UserVipInfo> vipInfoList = this.list(queryWrapper);
        return convertToVipUserInfoVO(vipInfoList);
    }
    
    /**
     * 转换UserVipInfo列表为VipUserInfoVO列表
     */
    private List<VipUserInfoVO> convertToVipUserInfoVO(List<UserVipInfo> vipInfoList) {
        List<VipUserInfoVO> result = new ArrayList<>();
        
        for (UserVipInfo vipInfo : vipInfoList) {
            VipUserInfoVO vipUserInfoVO = new VipUserInfoVO();
            BeanUtils.copyProperties(vipInfo, vipUserInfoVO);
            
            // 查询用户基本信息
            User user = userService.getById(vipInfo.getUserId());
            if (user != null) {
                vipUserInfoVO.setUserAccount(user.getUserAccount());
                vipUserInfoVO.setUserName(user.getUserName());
                vipUserInfoVO.setUserAvatar(user.getUserAvatar());
            }
            
            // 计算是否过期和剩余天数
            Date now = new Date();
            if (vipInfo.getExpireTime() != null) {
                vipUserInfoVO.setIsExpired(vipInfo.getExpireTime().before(now));
                long diffInMillies = vipInfo.getExpireTime().getTime() - now.getTime();
                long diffInDays = diffInMillies / (24 * 60 * 60 * 1000);
                vipUserInfoVO.setRemainingDays(Math.max(0, diffInDays));
            } else {
                vipUserInfoVO.setIsExpired(true);
                vipUserInfoVO.setRemainingDays(0L);
            }
            
            result.add(vipUserInfoVO);
        }
        
        return result;
    }
}




