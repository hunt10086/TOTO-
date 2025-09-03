package com.day.constant;

/**
 * VIP相关常量
 */
public interface VipConstant {
    
    /**
     * VIP默认时长（月）
     */
    Integer DEFAULT_VIP_DURATION_MONTHS = 6;
    
    /**
     * VIP状态：非VIP
     */
    Integer VIP_STATUS_NO = 0;
    
    /**
     * VIP状态：是VIP
     */
    Integer VIP_STATUS_YES = 1;
    
    /**
     * 兑换码状态：未使用
     */
    Integer CODE_STATUS_UNUSED = 0;
    
    /**
     * 兑换码状态：已使用
     */
    Integer CODE_STATUS_USED = 1;
    
    /**
     * 默认VIP等级
     */
    Integer DEFAULT_VIP_LEVEL = 1;
    
    /**
     * VIP兑换码分布式锁前缀
     */
    String VIP_CODE_LOCK_PREFIX = "vip:code:lock:";
}