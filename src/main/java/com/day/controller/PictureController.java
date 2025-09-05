package com.day.controller;

import cn.hutool.core.util.StrUtil;
import com.day.annotion.AuthCheck;
import com.day.api.aliyun.model.AliYunAiApi;
import com.day.api.aliyun.model.CreateOutPaintingTaskResponse;
import com.day.api.aliyun.model.GetOutPaintingTaskResponse;
import com.day.common.BaseResponse;
import com.day.common.ResultUtils;
import com.day.constant.UserConstant;
import com.day.domain.Picture;
import com.day.domain.User;
import com.day.domain.request.picture.*;
import com.day.domain.vo.PictureTagCategory;
import com.day.domain.vo.PictureVo;
import com.day.exception.BusinessException;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.service.PictureService;
import com.day.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.day.constant.RedisConstant.REDIS_PICTURE_AI_LOCK;

/**
 * @Author daylight
 * @Date 2025/7/28 16:57
 */
@RestController
@RequestMapping("picture")
//@Tag(name = "图片管理", description = "图片相关接口")
@Slf4j
public class PictureController {

    @Resource
    private UserService userService;

    @Resource
    private PictureService pictureService;

    @Resource
    private AliYunAiApi aliYunAiApi;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 上传图片（可重新上传）
     */
    @PostMapping("/upload")
    @Operation(summary = "上传图片", description = "上传图片文件到指定空间")
    public BaseResponse<PictureVo> uploadPicture(
            @RequestPart("file") MultipartFile multipartFile,
            Long id,
            Long spaceId,
            HttpServletRequest request) {
        User loginUser = userService.getCurrentUser(request);
        PictureVo pictureVO = pictureService.uploadPicture(multipartFile, id, loginUser, spaceId);
        return ResultUtils.success(pictureVO);
    }

    /**
     * 上传图片（可重新上传）
     */
    @PostMapping("/upload/url")
    @Operation(summary = "通过URL上传图片", description = "通过图片URL上传图片到指定空间")
    public BaseResponse<PictureVo> uploadPictureByUrl(
            String url,
            Long id,
            Long spaceId,
            HttpServletRequest request) {
        User loginUser = userService.getCurrentUser(request);
        PictureVo pictureVO = pictureService.uploadPicture(url, id, loginUser, spaceId);
        return ResultUtils.success(pictureVO);
    }

    /**
     * 删除图片
     */
    @GetMapping("/delete")
    @Operation(summary = "删除图片", description = "删除指定的图片")
    public BaseResponse<Boolean> deletePicture(HttpServletRequest request, Long picId) {
        User loginUser = userService.getCurrentUser(request);
            boolean res = pictureService.DeletePic(loginUser, picId);
        if (res) {
            return ResultUtils.success(true);
        } else {
            return ResultUtils.error(ErrorCode.OPERATION_ERROR, "删除失败");
        }
    }

    /**
     * 管理员搜索图片
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @PostMapping("/search")
    @Operation(summary = "搜索图片", description = "管理员搜索图片")
    public BaseResponse<List<Picture>> searchPicture(@RequestBody PictureQueryRequest pictureQueryRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.NOT_LOGIN_ERROR);
        User loginUser = userService.getCurrentUser(request);
        return ResultUtils.success(pictureService.getPicList(pictureQueryRequest, loginUser));
    }

    /**
     * 普通用户搜索封装图片
     */
    @PostMapping("search/vo")
    @Operation(summary = "搜索图片视图", description = "用户搜索图片并返回视图对象")
    public BaseResponse<List<PictureVo>> searchPictureVo(@RequestBody PictureQueryRequest pictureQueryRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.NOT_LOGIN_ERROR);
        User loginUser = userService.getCurrentUser(request);
        return ResultUtils.success(pictureService.getPictureVoList(pictureQueryRequest, loginUser));
    }

    /**
     * 管理员更新图片
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "更新图片", description = "管理员更新图片信息")
    public BaseResponse<Boolean> updatePicture(@RequestBody PictureUpdateRequest pictureUpdateRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(pictureUpdateRequest == null, ErrorCode.OPERATION_ERROR, "请求参数为空");
        ThrowUtils.throwIf(request == null, ErrorCode.NOT_LOGIN_ERROR);
        User loginUser = userService.getCurrentUser(request);
        return ResultUtils.success(pictureService.UpdatePicture(pictureUpdateRequest, loginUser));
    }

    /**
     * 用户编辑图片
     */
    @PostMapping("/edit")
    @Operation(summary = "编辑图片", description = "用户编辑自己的图片信息")
    public BaseResponse<Boolean> editPicture(@RequestBody PictureEditRequest pictureEditRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(pictureEditRequest == null, ErrorCode.OPERATION_ERROR, "请求参数为空");
        ThrowUtils.throwIf(request == null, ErrorCode.NOT_LOGIN_ERROR);
        User loginUser = userService.getCurrentUser(request);
        return ResultUtils.success(pictureService.editPicture(pictureEditRequest, loginUser));
    }

    /**
     * 管理员根据id获取图片
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @GetMapping("/get")
    @Operation(summary = "获取图片", description = "管理员根据ID获取图片详情")
    public BaseResponse<Picture> getPicture(Long id, HttpServletRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.NOT_LOGIN_ERROR);
        Picture picture = pictureService.getPicture(id);
        if (picture == null) {
            return ResultUtils.error(ErrorCode.NOT_FOUND_ERROR, null);
        } else {
            return ResultUtils.success(picture);
        }
    }

    /**
     * 普通用户根据id获取图片
     */
    @GetMapping("/get/vo")
    @Operation(summary = "获取图片视图", description = "用户根据ID获取图片视图对象")
    public BaseResponse<PictureVo> getPictureVo(Long id, HttpServletRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.NOT_LOGIN_ERROR);
        PictureVo pictureVo = pictureService.getPicVo(id);
        if (pictureVo == null) {
            return ResultUtils.error(ErrorCode.NOT_FOUND_ERROR, null);
        } else {
            return ResultUtils.success(pictureVo);
        }
    }


    /**
     * 图片 标签，分类
     */
    @GetMapping("/tag_category")
    @Operation(summary = "获取图片标签分类", description = "获取图片的标签和分类列表")
    public BaseResponse<PictureTagCategory> listPictureTagCategory() {
        PictureTagCategory pictureTagCategory = new PictureTagCategory();
        List<String> tagList = Arrays.asList("热门", "搞笑", "生活", "高清", "艺术", "校园", "背景", "创意", "二次元","美女","潮流","大自然");
        List<String> categoryList = Arrays.asList("默认", "表情包", "素材", "海报", "壁纸");
        pictureTagCategory.setTagList(tagList);
        pictureTagCategory.setCategoryList(categoryList);
        return ResultUtils.success(pictureTagCategory);
    }

    /**
     * 管理员审核图片
     *
     * @param pictureReviewRequest 图片审核请求
     * @param request              HTTP请求对象
     * @return 审核是否成功
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @PostMapping("/review")
    @Operation(summary = "审核图片", description = "管理员审核图片内容")
    public BaseResponse<Boolean> reviewPicture(@RequestBody PictureReviewRequest pictureReviewRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(pictureReviewRequest == null, ErrorCode.NOT_LOGIN_ERROR);
        User loginUser = userService.getCurrentUser(request);
        boolean res = pictureService.doPictureReview(pictureReviewRequest, loginUser);
        return ResultUtils.success(res);
    }


    /**
     * 管理员批量上传图片
     *
     * @param pictureUploadByBatchRequest 批量上传请求
     * @param request                      HTTP请求对象
     * @return 成功上传的图片数量
     */
    @PostMapping("/upload/batch")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "批量上传图片", description = "管理员批量上传图片")
    public BaseResponse<Integer> uploadPictureByBatch(
            @RequestBody PictureUploadByBatchRequest pictureUploadByBatchRequest,
            HttpServletRequest request
    ) {
        ThrowUtils.throwIf(pictureUploadByBatchRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getCurrentUser(request);
        int uploadCount = pictureService.uploadPictureByBatch(pictureUploadByBatchRequest, loginUser);
        return ResultUtils.success(uploadCount);
    }

    
    @PostMapping("/edit/batch")
    @Operation(summary = "批量编辑图片", description = "批量编辑图片信息")
    public BaseResponse<Boolean> editPictureByBatch(@RequestBody PictureEditByBatchRequest pictureEditByBatchRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.NOT_LOGIN_ERROR);
        User loginUser = userService.getCurrentUser(request);
        pictureService.batchEditPicture(pictureEditByBatchRequest, loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 创建 AI 扩图任务
     */
    @PostMapping("/out_painting/create_task")
    @Operation(summary = "创建AI扩图任务", description = "创建AI图片扩展任务")
    public BaseResponse<CreateOutPaintingTaskResponse> createPictureOutPaintingTask(
            @RequestBody CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest,
            HttpServletRequest request) {
        if (createPictureOutPaintingTaskRequest == null || createPictureOutPaintingTaskRequest.getPictureId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getCurrentUser(request);
        Long id=loginUser.getId();
        ThrowUtils.throwIf(id == null, ErrorCode.NOT_LOGIN_ERROR);
        String key = REDIS_PICTURE_AI_LOCK + id;
        String value=stringRedisTemplate.opsForValue().get(key);
        if(value!=null&& loginUser.getIsVip()==0){
            long num= Long.parseLong(value);
            if(num>=1){
                throw new BusinessException(ErrorCode.PARAMS_ERROR,"普通用户每天只能扩图两次");
            }
        }
        CreateOutPaintingTaskResponse response = pictureService.createPictureOutPaintingTask(createPictureOutPaintingTaskRequest, loginUser);
        if(value==null){
            stringRedisTemplate.opsForValue().set(key,"0",1, TimeUnit.DAYS);
        }else{
            stringRedisTemplate.opsForValue().set(key,String.valueOf(Long.parseLong(value)+1),1, TimeUnit.DAYS);
        }
        return ResultUtils.success(response);
    }

    /**
     * 查询 AI 扩图任务
     */
    @GetMapping("/out_painting/get_task")
    @Operation(summary = "查询AI扩图任务", description = "查询AI图片扩展任务状态")
    public BaseResponse<GetOutPaintingTaskResponse> getPictureOutPaintingTask(String taskId) {
        ThrowUtils.throwIf(StrUtil.isBlank(taskId), ErrorCode.PARAMS_ERROR);
        GetOutPaintingTaskResponse task = aliYunAiApi.getOutPaintingTask(taskId);
        return ResultUtils.success(task);
    }


}
