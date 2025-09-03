package com.day.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.day.Enum.SpaceLevelEnum;
import com.day.domain.Space;
import com.day.domain.User;
import com.day.domain.UserVipInfo;
import com.day.domain.VipRedemptionCodes;
import com.day.exception.BusinessException;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.mapper.SpaceMapper;
import com.day.mapper.VipRedemptionCodesMapper;
import com.day.service.UserService;
import com.day.service.UserVipInfoService;
import com.day.service.VipRedemptionCodesService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.day.constant.UserConstant.ADMIN_ROLE;
import static com.day.constant.VipConstant.*;

/**
* @author 666
* @description 针对表【vip_redemption_codes】的数据库操作Service实现
* @createDate 2025-09-03 11:57:32
*/
@Service
public class VipRedemptionCodesServiceImpl extends ServiceImpl<VipRedemptionCodesMapper, VipRedemptionCodes>
    implements VipRedemptionCodesService{

    @Resource
    private VipRedemptionCodesMapper vipRedemptionCodesMapper;
    
    @Resource
    private UserService userService;
    
    @Resource
    private UserVipInfoService userVipInfoService;
    
    @Resource
    private RedissonClient redissonClient;

    @Resource
    private SpaceMapper spaceMapper;

    @Resource
    private TransactionTemplate transactionTemplate;

    @Override
    public boolean addCode(User user){
        if(!user.getUserRole().equals(ADMIN_ROLE)){
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        VipRedemptionCodes code = new VipRedemptionCodes();
        code.setVipCode(generateRedemptionCode());
        code.setIsUsed(0);
        return vipRedemptionCodesMapper.insert(code) > 0;
    }

    @Override
    public boolean useCode(String code, User user) {
        if (code == null || code.trim().isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "兑换码不能为空");
        }
        
        if (user == null || user.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        
        // 使用分布式锁锁住同一兑换码
        String lockKey = VIP_CODE_LOCK_PREFIX + code;
        RLock lock = redissonClient.getLock(lockKey);
        
        try {
            // 尝试获取锁，最多等待10秒，锁定30秒
            boolean isLocked = lock.tryLock(10, 30, TimeUnit.SECONDS);
            if (!isLocked) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "系统繁忙，请稍后重试");
            }
            
            // 使用编程式事务处理兑换码使用逻辑
            Boolean result = transactionTemplate.execute(status -> {
                try {
                    // 查询兑换码是否存在
                    QueryWrapper<VipRedemptionCodes> queryWrapper = new QueryWrapper<>();
                    queryWrapper.eq("vip_code", code);
                    VipRedemptionCodes redemptionCode = vipRedemptionCodesMapper.selectOne(queryWrapper);
                    
                    if (redemptionCode == null) {
                        throw new BusinessException(ErrorCode.PARAMS_ERROR, "兑换码不存在");
                    }
                    
                    // 检查兑换码是否已使用
                    if (CODE_STATUS_USED.equals(redemptionCode.getIsUsed())) {
                        throw new BusinessException(ErrorCode.PARAMS_ERROR, "兑换码已被使用");
                    }
                    
                    // 更新兑换码状态
                    redemptionCode.setIsUsed(CODE_STATUS_USED);
                    redemptionCode.setUserId(user.getId());
                    int updateCodeResult = vipRedemptionCodesMapper.updateById(redemptionCode);
                    if (updateCodeResult <= 0) {
                        throw new BusinessException(ErrorCode.SYSTEM_ERROR, "兑换码使用失败");
                    }
                    
                    // 查询用户VIP信息
                    QueryWrapper<UserVipInfo> vipQueryWrapper = new QueryWrapper<>();
                    vipQueryWrapper.eq("user_id", user.getId());
                    UserVipInfo userVipInfo = userVipInfoService.getOne(vipQueryWrapper);
                    
                    Date now = new Date();
                    
                    if (userVipInfo == null) {
                        // 用户没有VIP信息，创建新的VIP信息
                        userVipInfo = new UserVipInfo();
                        userVipInfo.setUserId(user.getId());
                        userVipInfo.setIsVip(VIP_STATUS_YES);
                        userVipInfo.setVipLevel(DEFAULT_VIP_LEVEL);
                        userVipInfo.setStartTime(now);
                        
                        // 计算过期时间（当前时间 + 6个月）
                        LocalDateTime expireDateTime = LocalDateTime.now().plusMonths(DEFAULT_VIP_DURATION_MONTHS);
                        Date newExpireTime = Date.from(expireDateTime.atZone(ZoneId.systemDefault()).toInstant());
                        userVipInfo.setExpireTime(newExpireTime);
                        userVipInfo.setCreateTime(now);
                        userVipInfo.setUpdateTime(now);
                        userVipInfo.setIsDelete(0);
                        
                        boolean saveResult = userVipInfoService.save(userVipInfo);
                        if (!saveResult) {
                            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "VIP信息创建失败");
                        }
                    } else {
                        // 用户已有VIP信息，延长VIP时间
                        Date currentExpireTime = userVipInfo.getExpireTime();
                        LocalDateTime baseTime;
                        
                        // 如果当前VIP已过期，从现在开始计算；否则从过期时间开始计算
                        if (currentExpireTime == null || currentExpireTime.before(now)) {
                            baseTime = LocalDateTime.now();
                        } else {
                            baseTime = currentExpireTime.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
                        }
                        
                        // 延长6个月
                        LocalDateTime newExpireDateTime = baseTime.plusMonths(DEFAULT_VIP_DURATION_MONTHS);
                        Date newExpireTime = Date.from(newExpireDateTime.atZone(ZoneId.systemDefault()).toInstant());
                        
                        userVipInfo.setIsVip(VIP_STATUS_YES);
                        userVipInfo.setExpireTime(newExpireTime);
                        userVipInfo.setUpdateTime(now);
                        
                        boolean updateResult = userVipInfoService.updateById(userVipInfo);
                        if (!updateResult) {
                            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "VIP信息更新失败");
                        }
                    }
                    
                    // 更新用户表中的VIP状态
                    user.setIsVip(VIP_STATUS_YES);
                    boolean updateUserResult = userService.updateById(user);
                    if (!updateUserResult) {
                        throw new BusinessException(ErrorCode.SYSTEM_ERROR, "用户VIP状态更新失败");
                    }
                    
                    return true;
                    
                } catch (BusinessException e) {
                    // 标记事务回滚
                    status.setRollbackOnly();
                    throw e;
                } catch (Exception e) {
                    // 标记事务回滚
                    status.setRollbackOnly();
                    throw new BusinessException(ErrorCode.SYSTEM_ERROR, "系统异常: " + e.getMessage());
                }
            });
            
            return result != null && result;
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "系统异常");
        } finally {
            // 释放锁
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    public Boolean checkVipStatus(HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);
        QueryWrapper<UserVipInfo> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", user.getId());
        UserVipInfo userVipInfo = userVipInfoService.getOne(queryWrapper);

        boolean isValidVip = false;
        if (userVipInfo != null && userVipInfo.getIsVip() == 1) {
            // 检查是否过期
            if (userVipInfo.getExpireTime() != null && userVipInfo.getExpireTime().after(new java.util.Date())) {
                isValidVip = true;
            }
        }

        return isValidVip;
    }

    /**
     *
     * @param request
     * VIP到期更新容量
     * @return
     */
    @Override
    public boolean checkVipTime(HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);
        boolean isValidVip = checkVipStatus(request);
        if(!isValidVip&&user.getIsVip()==1&&!user.getUserRole().equals(ADMIN_ROLE)){
            transactionTemplate.execute(status -> {
                user.setIsVip(0);
                userService.updateById(user);
                List<Space> list=spaceMapper.selectList(new QueryWrapper<Space>().eq("user_id",user.getId()));
                for (Space space : list) {
                    space.setSpaceLevel(SpaceLevelEnum.COMMON.getValue());
                    space.setMaxCount(SpaceLevelEnum.COMMON.getMaxCount());
                    space.setMaxSize(SpaceLevelEnum.COMMON.getMaxSize());
                }
                return true;
            });

        }
        return true;
    }

    private String generateRedemptionCode() {
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder code = new StringBuilder();

        for (int i = 0; i < 16; i++) {
            if (i > 0 && i % 4 == 0) {
                code.append("-");
            }
            int index = (int) (Math.random() * characters.length());
            code.append(characters.charAt(index));
        }

        return code.toString();
    }


}




