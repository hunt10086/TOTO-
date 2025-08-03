package com.day.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.day.domain.Picture;
import com.baomidou.mybatisplus.extension.service.IService;
import com.day.domain.User;
import com.day.domain.request.picture.*;
import com.day.domain.vo.PictureVo;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * @author 666
 * @description 针对表【picture(图片)】的数据库操作Service
 * @createDate 2025-07-28 15:05:18
 */
public interface PictureService extends IService<Picture> {


    /**
     * 上传图片
     *
     * @param inputSource
     * @param id
     * @param loginUser
     * @return
     */

    PictureVo uploadPicture(Object inputSource, Long id, User loginUser);

    PictureVo uploadPicture(Object inputSource, String namePre, User loginUser);

    /**
     * 删除用户
     * @param user
     * @param picId
     * @return
     */
    boolean DeletePic(User user, Long picId);

    boolean UpdatePicture(PictureUpdateRequest pictureUpdateRequest, User user);

    QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest);

    PictureVo getPictureVO(Picture picture);

    void fillReviewParams(Picture picture, User loginUser);

    PictureVo getPicVo(Long id);

    void validPicture(Picture picture);

    boolean editPicture(PictureEditRequest pictureEditRequest, User user);

    Picture getPicture(Long id);

    List<Picture> getPicList(PictureQueryRequest pictureQueryRequest, User user);

    List<PictureVo> getPictureVoList(PictureQueryRequest pictureQueryRequest, User user);
    /**
     * 图片审核
     *
     * @param pictureReviewRequest
     * @param loginUser
     */
    boolean doPictureReview(PictureReviewRequest pictureReviewRequest, User loginUser);

    /**
     * 批量抓取和创建图片
     *
     * @param pictureUploadByBatchRequest
     * @param loginUser
     * @return 成功创建的图片数
     */
    Integer uploadPictureByBatch(
            PictureUploadByBatchRequest pictureUploadByBatchRequest,
            User loginUser
    );


    @Async
    void clearPictureFile(Picture oldPicture);
}
