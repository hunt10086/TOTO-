package com.day.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.day.domain.Picture;
import com.baomidou.mybatisplus.extension.service.IService;
import com.day.domain.User;
import com.day.domain.request.picture.PictureEditRequest;
import com.day.domain.request.picture.PictureQueryRequest;
import com.day.domain.request.picture.PictureUpdateRequest;
import com.day.domain.vo.PictureVo;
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
     * @param multipartFile
     * @param id
     * @param loginUser
     * @return
     */
    PictureVo uploadPicture(MultipartFile multipartFile,
                            Long id,
                            User loginUser);

    boolean DeletePic(User user, Long picId);

    boolean UpdatePicture(PictureUpdateRequest pictureUpdateRequest, User user);

    QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest);

    PictureVo getPictureVO(Picture picture);

    PictureVo getPicVo(Long id);

    void validPicture(Picture picture);

    boolean editPicture(PictureEditRequest pictureEditRequest, User user);

    Picture getPicture(Long id);

    List<Picture> getPicList(PictureQueryRequest pictureQueryRequest, User user);

    List<PictureVo> getPictureVoList(PictureQueryRequest pictureQueryRequest, User user);
}
