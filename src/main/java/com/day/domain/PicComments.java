package com.day.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 图片评论表
 * @TableName pic_comments
 */
@TableName(value ="pic_comments")
@Data
public class PicComments {
    /**
     * 评论主键ID
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private Long id;

    /**
     * 图片ID
     */
    private Long pictureId;

    /**
     * 评论用户ID
     */
    private Long userId;

    /**
     * 用户评论内容
     */
    private String comment;

    /**
     * 创建时间
     */
    private Date createTime;
}