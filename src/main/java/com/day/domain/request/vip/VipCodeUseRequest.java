package com.day.domain.request.vip;

import lombok.Data;

import java.io.Serializable;

/**
 * VIP兑换码使用请求
 */
@Data
public class VipCodeUseRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 兑换码
     */
    private String code;
}