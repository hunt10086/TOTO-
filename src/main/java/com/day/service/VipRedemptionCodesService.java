package com.day.service;

import com.day.domain.User;
import com.day.domain.VipRedemptionCodes;
import com.baomidou.mybatisplus.extension.service.IService;
import jakarta.servlet.http.HttpServletRequest;

/**
* @author 666
* @description 针对表【vip_redemption_codes】的数据库操作Service
* @createDate 2025-09-03 11:57:32
*/
public interface VipRedemptionCodesService extends IService<VipRedemptionCodes> {

    boolean addCode(User user);

    VipRedemptionCodes getCodes(User user);

    boolean useCode(String code, User user);

    Boolean checkVipStatus(HttpServletRequest request);

    boolean checkVipTime(HttpServletRequest request);
}
