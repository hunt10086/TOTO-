package com.day.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.day.domain.PicComments;
import com.day.domain.User;
import com.day.domain.request.comment.CommentRequest;
import com.day.domain.vo.PicCommentVO;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.mapper.PicCommentsMapper;
import com.day.service.PicCommentsService;
import com.day.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
* @author daylight
* @description 针对表【pic_comments(图片评论表)】的数据库操作Service实现
* @createDate 2025-10-06 14:08:32
*/
@Service
public class PicCommentsServiceImpl extends ServiceImpl<PicCommentsMapper, PicComments>
    implements PicCommentsService{

    @Resource
    private UserService userService;


    @Override
    public boolean addComment(CommentRequest commentRequest, HttpServletRequest request) {
        User currentUser = userService.getCurrentUser(request);
        ThrowUtils.throwIf(currentUser==null, ErrorCode.NOT_LOGIN_ERROR);
        PicComments picComments = new PicComments();
        picComments.setPictureId(commentRequest.getPictureId());
        picComments.setComment(commentRequest.getComment());
        picComments.setUserId(currentUser.getId());
        return this.save(picComments);
    }

    @Override
    public List<PicCommentVO> getCommentsByPictureId(Long pictureId, HttpServletRequest request) {
        User currentUser = userService.getCurrentUser(request);
        ThrowUtils.throwIf(currentUser==null, ErrorCode.NOT_LOGIN_ERROR);
        QueryWrapper<PicComments> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("picture_id", pictureId);
        queryWrapper.orderByDesc("create_time");
        List<PicComments> picCommentsList = this.list(queryWrapper);
        List<PicCommentVO> list = new ArrayList<>();
        for (PicComments picComments : picCommentsList) {
            PicCommentVO picCommentVO = new PicCommentVO();
            picCommentVO.setId(picComments.getId());
            picCommentVO.setPictureId(picComments.getPictureId());
            picCommentVO.setUserId(picComments.getUserId());
            picCommentVO.setComment(picComments.getComment());
            picCommentVO.setCreateTime(picComments.getCreateTime());
            User user = userService.lambdaQuery().eq(User::getId, currentUser.getId()).one();
            String name = user.getUserName();
            String url=user.getUserAvatar();
            picCommentVO.setUserName(name);
            picCommentVO.setUserAvatar(url);
            list.add(picCommentVO);
    }
        return list;
    }

}




