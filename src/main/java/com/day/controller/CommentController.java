package com.day.controller;


import com.day.common.BaseResponse;
import com.day.common.ResultUtils;
import com.day.domain.request.comment.CommentRequest;
import com.day.domain.vo.PicCommentVO;
import com.day.exception.ErrorCode;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("comment")
@Slf4j
public class CommentController {

    @Resource
    private com.day.service.PicCommentsService PicCommentsService;

    @PostMapping("/add")
    public BaseResponse<Boolean> addComment(@RequestBody CommentRequest commentRequest, HttpServletRequest request) {
        boolean b = PicCommentsService.addComment(commentRequest, request);
        if(b) {
            return ResultUtils.success(true);
        } else {
            return ResultUtils.error(ErrorCode.OPERATION_ERROR, "添加评论失败");
        }
    }

    @GetMapping("/list")
    public BaseResponse<List<PicCommentVO>> getCommentsByPictureId(Long pictureId, HttpServletRequest request) {
        return ResultUtils.success(PicCommentsService.getCommentsByPictureId(pictureId, request));
    }

}
