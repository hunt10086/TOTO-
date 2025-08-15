package com.day.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.day.api.aliyun.model.CreateOutPaintingTaskResponse;
import com.day.domain.Picture;
import com.day.domain.User;
import com.day.domain.request.picture.*;
import com.day.domain.vo.PictureVo;
import org.springframework.scheduling.annotation.Async;

import java.util.List;

/**
 * @author 666
 * @description 针对表【picture(图片)】的数据库操作Service
 * @createDate 2025-07-28 15:05:18
 */
public interface PictureService extends IService<Picture> {


    /**
     * 上传或更新图片
     *
     * @param inputSource 图片输入源（文件或URL）
     * @param id          图片ID（为空表示新增，非空表示更新）
     * @param loginUser   当前登录用户
     * @return 图片视图对象
     */
    PictureVo uploadPicture(Object inputSource, Long id, User loginUser,Long spaceId);

    /**
     * 上传新图片
     *
     * @param inputSource 图片输入源（文件或URL）
     * @param namePre     图片名称前缀
     * @param loginUser   当前登录用户
     * @return 图片视图对象
     */
    PictureVo uploadPicture(Object inputSource, String namePre, User loginUser);

    /**
     * 删除图片
     *
     * @param user  当前用户
     * @param picId 图片ID
     * @return 删除是否成功
     */
    boolean DeletePic(User user, Long picId);

    /**
     * 更新图片基本信息
     *
     * @param pictureUpdateRequest 图片更新请求
     * @param user                 当前用户
     * @return 更新是否成功
     */
    boolean UpdatePicture(PictureUpdateRequest pictureUpdateRequest, User user);

    /**
     * 构建图片查询条件
     *
     * @param pictureQueryRequest 图片查询请求
     * @return 查询条件包装器
     */
    QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest);

    /**
     * 将图片对象转换为图片视图对象
     *
     * @param picture 图片对象
     * @return 图片视图对象
     */
    PictureVo getPictureVO(Picture picture);

    /**
     * 填充图片审核参数
     *
     * @param picture   图片对象
     * @param loginUser 当前登录用户
     */
    void fillReviewParams(Picture picture, User loginUser);

    /**
     * 根据ID获取图片视图对象
     *
     * @param id 图片ID
     * @return 图片视图对象
     */
    PictureVo getPicVo(Long id);

    /**
     * 校验图片参数
     *
     * @param picture 图片对象
     */
    void validPicture(Picture picture);

    /**
     * 编辑图片信息
     *
     * @param pictureEditRequest 图片编辑请求
     * @param user               当前用户
     * @return 编辑是否成功
     */
    boolean editPicture(PictureEditRequest pictureEditRequest, User user);

    /**
     * 根据ID获取图片对象
     *
     * @param id 图片ID
     * @return 图片对象
     */
    Picture getPicture(Long id);

    /**
     * 获取图片列表（管理员权限）
     *
     * @param pictureQueryRequest 图片查询请求
     * @param user                当前用户
     * @return 图片对象列表
     */
    List<Picture> getPicList(PictureQueryRequest pictureQueryRequest, User user);

    /**
     * 获取图片视图对象列表
     *
     * @param pictureQueryRequest 图片查询请求
     * @param user                当前用户
     * @return 图片视图对象列表
     */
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

    /**
     * 异步清理图片文件（包括原图和缩略图）
     *
     * @param oldPicture 旧图片对象
     */
    @Async
    void clearPictureFile(Picture oldPicture);

/**
 * 批量编辑图片的方法
 *
 * @param pictureEditByBatchRequest 包含批量编辑图片请求参数的对象，例如需要编辑的图片列表、编辑操作类型等
 * @param loginUser 当前登录用户对象，用于验证用户权限和记录操作日志
 */
    void batchEditPicture(PictureEditByBatchRequest pictureEditByBatchRequest, User loginUser);

/**
 * 创建图片外部绘制任务的方法
 * 该方法用于接收用户请求并创建一个新的图片外部绘制任务
 *
 * @param createPictureOutPaintingTaskRequest 创建图片外部绘制任务的请求对象，包含创建任务所需的参数
 * @param loginUser 执行当前操作的用户对象，用于权限验证和用户信息获取
 * @return CreateOutPaintingTaskResponse 返回创建任务后的响应结果，包含任务ID、状态等信息
 */
    CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest, User loginUser);
}
