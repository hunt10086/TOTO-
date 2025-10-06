package com.day.domain.request.comment;

import lombok.Data;

@Data
public class CommentRequest {
    /**
     * 图片ID
     */
    private Long pictureId;

    /**
     * 用户评论内容
     */
    private String comment;

}
