package com.day.domain.request.space;

import lombok.Data;


import java.io.Serializable;

@Data
public class SpaceQueryRequest implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 用户 id
     */
    private Long userId;

    /**
     * 空间名称
     */
    private String spaceName;

    /**
     * 空间级别：0-普通版 1-专业版 2-旗舰版
     */
    private Integer spaceLevel;

    /**
     * 空间类型
     */
    private Integer spaceType;

    /**
     * 分页参数
     */

    private Integer current;

    private Integer pageSize;

    private static final long serialVersionUID = 1L;
}
