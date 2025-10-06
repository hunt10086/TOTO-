package com.day.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.day.domain.PicComments;
import com.day.domain.request.comment.CommentRequest;
import com.day.domain.vo.PicCommentVO;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
* @author daylight
* @description 针对表【pic_comments(图片评论表)】的数据库操作Service
* @createDate 2025-10-06 14:08:32
*/
public interface PicCommentsService extends IService<PicComments> {

    boolean addComment(CommentRequest commentRequest, HttpServletRequest request);

    List<PicCommentVO> getCommentsByPictureId(Long pictureId, HttpServletRequest request);
}
