package com.day.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.ZipUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.day.Enum.PictureReviewStatusEnum;
import com.day.Enum.SpaceRoleEnum;
import com.day.Enum.SpaceTypeEnum;
import com.day.api.aliyun.model.AliYunAiApi;
import com.day.api.aliyun.model.CreateOutPaintingTaskRequest;
import com.day.api.aliyun.model.CreateOutPaintingTaskResponse;
import com.day.constant.CaffeineConstant;
import com.day.domain.Picture;
import com.day.domain.Space;
import com.day.domain.User;
import com.day.domain.request.file.UploadPictureResult;
import com.day.domain.request.picture.*;
import com.day.domain.vo.PictureVo;
import com.day.domain.vo.UserVo;
import com.day.exception.BusinessException;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.manager.CosManager;
import com.day.manager.upload.PictureUploadTemplate;
import com.day.mapper.PictureMapper;
import com.day.mapper.SpaceMapper;
import com.day.service.PictureService;
import com.day.service.SpaceService;
import com.day.service.SpaceUserService;
import com.day.service.UserService;
import com.day.utlis.UrlParser;
import com.github.benmanes.caffeine.cache.Cache;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static com.day.constant.RedisConstant.REDIS_PICTURE;
import static com.day.constant.RedisConstant.REDIS_PICTURE_LIST;
import static com.day.constant.UserConstant.ADMIN_ROLE;

/**
 * @author 666
 * @description 针对表【picture(图片)】的数据库操作Service实现
 * @createDate 2025-07-28 15:05:18
 */
@Slf4j
@Service
public class PictureServiceImpl extends ServiceImpl<PictureMapper, Picture>
        implements PictureService {


    @Resource
    private PictureMapper pictureMapper;

    @Resource
    private SpaceService spaceService;

    @Resource
    private UserService userService;

    @Resource
    private UrlPictureUpload urlPictureUpload;

    @Resource
    private FilePictureUpload filePictureUpload;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private CosManager cosManager;

    @Resource
    private SpaceMapper spaceMapper;

    @Resource
    private TransactionTemplate transactionTemplate;

    @Resource
    private SpaceUserService spaceUserService;

    @Resource
    private AliYunAiApi aliYunAiApi;

    @Resource
    private Cache<String, String> caffeineCache;

    /**
     * 上传或更新图片
     *
     * @param inputSource 图片输入源（文件或URL）
     * @param id          图片ID（为空表示新增，非空表示更新）
     * @param loginUser   当前登录用户
     * @param spaceId     空间ID
     * @return 图片视图对象
     */
    @Override
    public PictureVo uploadPicture(Object inputSource, Long id, User loginUser, Long spaceId) {
        ThrowUtils.throwIf(inputSource == null, ErrorCode.OPERATION_ERROR, "图片为空");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        Space space = spaceMapper.selectById(spaceId);

        if (spaceId != null) {
            // 空间权限校验
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");

            if (space.getSpaceType().equals(SpaceTypeEnum.PRIVATE.getValue())) {
                //若为私有空间
                // 必须空间创建人（管理员）才能上传
                if (!loginUser.getId().equals(space.getUserId())) {
                    throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "没有空间权限");
                }
                // 校验额度
                if (space.getTotalCount() >= space.getMaxCount()) {
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, "空间条数不足");
                }
                if (space.getTotalSize() >= space.getMaxSize()) {
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, "空间大小不足");
                }
            } else {
                //公共空间校验权限
                spaceUserService.checkUserPremission(spaceId, loginUser, SpaceRoleEnum.EDITOR.getValue());
            }
        }

        Picture oldPicture = pictureMapper.selectById(id);
        //判断是新增图片还是修改图片
        if (id != null) {
            ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
            if (space!=null&&space.getSpaceType().equals(SpaceTypeEnum.PRIVATE.getValue()) && !Objects.equals(loginUser.getUserRole(), ADMIN_ROLE) && !Objects.equals(loginUser.getId(), oldPicture.getUserId())) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
            }
            Long oldSpaceId = oldPicture.getSpaceId();
            if (spaceId != null) {
                if (!Objects.equals(oldSpaceId, spaceId)) {
                    throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
                }
            } else {
                if (oldSpaceId != null) {
                    spaceId = oldSpaceId;
                }
            }
        }

        //上传图片

        //根据用户id划分目录
        String path;
        if (spaceId != null) {
            path = String.format("private/%s", spaceId);
        } else {
            path = String.format("public/%s", loginUser.getId());
        }
        PictureUploadTemplate pictureUploadTemplate = filePictureUpload;
        if (inputSource instanceof String) {
            pictureUploadTemplate = urlPictureUpload;
        }
        UploadPictureResult uploadPictureResult = pictureUploadTemplate.uploadPicture(inputSource, path);


        //创建图片
        Picture picture = new Picture();
        if (id != null) {
            picture.setId(id);
            picture.setEditTime(new Date());
            this.clearPictureFile(picture);
        }
        picture.setOriginUrl(uploadPictureResult.getOriginUrl());
        picture.setUrl(uploadPictureResult.getUrl());
        picture.setThumbnailUrl(uploadPictureResult.getThumbnailUrl());
        picture.setName(uploadPictureResult.getPicName());
        picture.setPicSize(uploadPictureResult.getPicSize());
        picture.setPicHeight(uploadPictureResult.getPicHeight());
        picture.setPicWidth(uploadPictureResult.getPicWidth());
        picture.setPicFormat(uploadPictureResult.getPicFormat());
        picture.setPicScale(uploadPictureResult.getPicScale());
        picture.setUserId(loginUser.getId());
        picture.setSpaceId(spaceId);
        if (spaceId == null) {
            this.fillReviewParams(picture, loginUser);
        } else {
            picture.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
        }


        Long finalSpaceId = spaceId;
        transactionTemplate.execute(status -> {
            boolean result = this.saveOrUpdate(picture);
            ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "图片上传失败");
            if (finalSpaceId != null) {
                if (oldPicture != null) {
                    boolean update = spaceService.lambdaUpdate()
                            .eq(Space::getId, finalSpaceId)
                            .setSql("total_size =total_size -" + oldPicture.getPicSize())
                            .setSql("total_size = total_size + " + picture.getPicSize())
                            .update();
                    ThrowUtils.throwIf(!update, ErrorCode.OPERATION_ERROR, "额度更新失败");
                } else {
                    boolean update = spaceService.lambdaUpdate()
                            .eq(Space::getId, finalSpaceId)
                            .setSql("total_size = total_size + " + picture.getPicSize())
                            .setSql("total_count=total_count + 1")
                            .update();
                    ThrowUtils.throwIf(!update, ErrorCode.OPERATION_ERROR, "额度更新失败");
                }

            }
            return null;
        });
        return PictureVo.toPictureVo(picture);
    }

    /**
     * 批量上传新图片赋予前缀名
     *
     * @param inputSource 图片输入源（文件或URL）
     * @param namePre     图片名称前缀
     * @param loginUser   当前登录用户
     * @return 图片视图对象
     */
    @Override
    public PictureVo uploadPicture(Object inputSource, String namePre, User loginUser) {
        ThrowUtils.throwIf(inputSource == null, ErrorCode.OPERATION_ERROR, "图片为空");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        //上传图片
        //根据用户id划分目录
        String path = String.format("public/%s", loginUser.getId());
        PictureUploadTemplate pictureUploadTemplate = filePictureUpload;
        if (inputSource instanceof String) {
            pictureUploadTemplate = urlPictureUpload;
        }
        UploadPictureResult uploadPictureResult = pictureUploadTemplate.uploadPicture(inputSource, path);

        if (StrUtil.isBlank(namePre)) {
            namePre = uploadPictureResult.getPicName();
        }
        //创建图片
        Picture picture = new Picture();
        picture.setUrl(uploadPictureResult.getUrl());
        picture.setName(namePre);
        picture.setPicSize(uploadPictureResult.getPicSize());
        picture.setPicHeight(uploadPictureResult.getPicHeight());
        picture.setPicWidth(uploadPictureResult.getPicWidth());
        picture.setPicFormat(uploadPictureResult.getPicFormat());
        picture.setPicScale(uploadPictureResult.getPicScale());
        picture.setUserId(loginUser.getId());
        picture.setOriginUrl(uploadPictureResult.getOriginUrl());
        picture.setThumbnailUrl(uploadPictureResult.getThumbnailUrl());
        this.fillReviewParams(picture, loginUser);

        boolean res = this.saveOrUpdate(picture);
        ThrowUtils.throwIf(!res, ErrorCode.OPERATION_ERROR, "图片上传失败");
        return PictureVo.toPictureVo(picture);
    }

    /**
     * 删除图片
     *
     * @param user  当前用户
     * @param picId 图片ID
     * @return 删除是否成功
     */
    @Override
    public boolean DeletePic(User user, Long picId) {
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR, "未登录");
        ThrowUtils.throwIf(picId == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");

        Picture picture = this.lambdaQuery().eq(Picture::getId, picId).one();
        if (picture == null) {
            return false;
        }
        Long userId = picture.getUserId();
        //判断是否有权限
        if (!user.getUserRole().equals(ADMIN_ROLE) && !Objects.equals(user.getId(), userId)) {
            return false;
        }
        // 开启事务
        transactionTemplate.execute(status -> {
            // 操作数据库
            this.clearPictureFile(picture);
            boolean result = this.removeById(picId);
            ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
            // 释放额度
            Long spaceId = picture.getSpaceId();
            Space space = spaceMapper.selectById(spaceId);
            if (spaceId != null) {
                //公共空间校验权限
                if (space != null && space.getSpaceType().equals(SpaceTypeEnum.TEAM.getValue())) {
                    spaceUserService.checkUserPremission(spaceId, user, SpaceRoleEnum.EDITOR.getValue());
                }
                boolean update = spaceService.lambdaUpdate()
                        .eq(Space::getId, spaceId)
                        .setSql("total_size = total_size - " + picture.getPicSize())
                        .setSql("total_count = total_count - 1")
                        .update();
                ThrowUtils.throwIf(!update, ErrorCode.OPERATION_ERROR, "额度更新失败");
            }
            return true;
        });
        return true;
    }

    /**
     * 更新图片基本信息
     *
     * @param pictureUpdateRequest 图片更新请求
     * @param user                 当前用户
     * @return 更新是否成功
     */
    @Override
    public boolean UpdatePicture(PictureUpdateRequest pictureUpdateRequest, User user) {
        ThrowUtils.throwIf(pictureUpdateRequest == null, ErrorCode.NOT_FOUND_ERROR);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);
        PictureVo pictureVo = new PictureVo();
        Long id = pictureUpdateRequest.getId();
        ThrowUtils.throwIf(id == null, ErrorCode.NOT_FOUND_ERROR);
        BeanUtils.copyProperties(pictureUpdateRequest, pictureVo);
        Picture picture = PictureVo.toPicture(pictureVo);
        this.validPicture(picture);
        this.fillReviewParams(picture, user);
        picture.setUpdateTime(new Date());
        int i = pictureMapper.updateById(picture);
        return i > 0;
    }

    /**
     * 编辑图片信息
     *
     * @param pictureEditRequest 图片编辑请求
     * @param user               当前用户
     * @return 编辑是否成功
     */
    @Override
    public boolean editPicture(PictureEditRequest pictureEditRequest, User user) {
        ThrowUtils.throwIf(pictureEditRequest == null, ErrorCode.NOT_FOUND_ERROR);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);
        Long id = pictureEditRequest.getId();
        ThrowUtils.throwIf(id == null, ErrorCode.NOT_FOUND_ERROR);
        Picture picture = pictureMapper.selectById(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        Long spaceId = picture.getSpaceId();
        //判断是否有权限
        if (spaceId != null) {
            Space space = spaceMapper.selectById(spaceId);
            if (space != null && space.getSpaceType().equals(SpaceTypeEnum.TEAM.getValue()))
                spaceUserService.checkUserPremission(spaceId, user, SpaceRoleEnum.EDITOR.getValue());
        } else {
            if (!Objects.equals(picture.getUserId(), user.getId())) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
            }
        }
        picture.setTags(JSONUtil.toJsonStr(pictureEditRequest.getTags()));
        BeanUtils.copyProperties(pictureEditRequest, picture);

        this.validPicture(picture);
        picture.setEditTime(new Date());
        //this.fillReviewParams(picture, user);
        int i = pictureMapper.updateById(picture);
        return i > 0;
    }

    /**
     * 根据ID获取图片对象
     * 该方法用于从数据库中查询指定ID的图片信息
     *
     * @param id 图片ID，必须为非空且大于等于0的有效值
     * @return 图片对象
     */
    @Override
    public Picture getPicture(Long id) {
        if (id == null || id < 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        return pictureMapper.selectById(id);
    }

    /**
     * 获取图片列表（管理员权限）
     *
     * @param pictureQueryRequest 图片查询请求
     * @param user                当前用户
     * @return 图片对象列表
     */
    @Override
    public List<Picture> getPicList(PictureQueryRequest pictureQueryRequest, User user) {
        ThrowUtils.throwIf(pictureQueryRequest == null, ErrorCode.NOT_FOUND_ERROR);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);

        if (!ADMIN_ROLE.equals(user.getUserRole())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        int pageSize = pictureQueryRequest.getPageSize();
        int count = pictureQueryRequest.getCurrent();
        if (count < 1 || pageSize < 1) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        //默认查询公共图库
        pictureQueryRequest.setFlag(true);
        QueryWrapper<Picture> queryWrapper = this.getQueryWrapper(pictureQueryRequest);
        Page<Picture> page = new Page<>(count, pageSize);
        return pictureMapper.selectList(page, queryWrapper);
    }

    /**
     * 获取图片视图对象列表（带Redis缓存）
     * @param pictureQueryRequest 图片查询请求
     * @param user                当前用户
     * @return 图片视图对象列表
     */
    @Override
    public List<PictureVo> getPictureVoList(PictureQueryRequest pictureQueryRequest, User user) {
        ThrowUtils.throwIf(pictureQueryRequest == null, ErrorCode.NOT_FOUND_ERROR);
        ThrowUtils.throwIf(user.getId() == null, ErrorCode.NOT_LOGIN_ERROR);

        int pageSize = pictureQueryRequest.getPageSize();
        int count = pictureQueryRequest.getCurrent();

        if (pageSize > 36) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        if (count < 1 || pageSize < 1) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        //默认查询公共图库
        pictureQueryRequest.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
        pictureQueryRequest.setFlag(true);
        if (pictureQueryRequest.getSpaceId() != null) {
            Space space = spaceMapper.selectById(pictureQueryRequest.getSpaceId());
            if (space.getSpaceType().equals(SpaceTypeEnum.PRIVATE.getValue()) && !Objects.equals(pictureQueryRequest.getUserId(), user.getId())) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
            }
            pictureQueryRequest.setFlag(false);
        }
        String json = JSONUtil.toJsonStr(pictureQueryRequest);
        String caffeineKey= CaffeineConstant.PICTURE+CaffeineConstant.LIST+compress(json);
        // 从本地缓存中查询
        String cachedValue = caffeineCache.getIfPresent(caffeineKey);
        if (cachedValue != null) {
            // 如果缓存命中，返回结果
            return JSONUtil.toList(caffeineCache.getIfPresent(caffeineKey), PictureVo.class);
        }

        String redisKey = REDIS_PICTURE + REDIS_PICTURE_LIST + compress(json);
        if (stringRedisTemplate.opsForValue().get(redisKey) != null) {
            String value = stringRedisTemplate.opsForValue().get(redisKey);
            caffeineCache.put(caffeineKey,value);
            return JSONUtil.toList(value, PictureVo.class);
        }
        QueryWrapper<Picture> queryWrapper = this.getQueryWrapper(pictureQueryRequest);
        if (!pictureQueryRequest.isFlag()) {
            queryWrapper.eq("space_id", pictureQueryRequest.getSpaceId());
        }
        Page<Picture> page = new Page<>(count, pageSize);
        List<PictureVo> picVoList = new ArrayList<>();
        List<Picture> picList = pictureMapper.selectList(page, queryWrapper);
        picList.stream().map(this::getPictureVO).forEach(picVoList::add);
        int cacheExpireTime = 300 + RandomUtil.randomInt(0, 300);
        if(pictureQueryRequest.getSpaceId()!=null){
            return picVoList;
        }
        String value=JSONUtil.toJsonStr(picVoList);
        stringRedisTemplate.opsForValue().set(redisKey, value, cacheExpireTime, TimeUnit.SECONDS);
        return picVoList;
    }

    /**
     * 执行图片审核操作
     *
     * @param pictureReviewRequest 图片审核请求
     * @param loginUser            当前登录用户
     * @return 审核是否成功
     */
    @Override
    public boolean doPictureReview(PictureReviewRequest pictureReviewRequest, User loginUser) {
        Long id = loginUser.getId();
        Integer reviewStatus = pictureReviewRequest.getReviewStatus();
        PictureReviewStatusEnum pictureReviewStatusEnum = PictureReviewStatusEnum.getEnumByValue(reviewStatus);
        if (id == null || pictureReviewStatusEnum == null || PictureReviewStatusEnum.REVIEWING.equals(pictureReviewStatusEnum)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Long pictureId = pictureReviewRequest.getId();
        Picture oldPicture = pictureMapper.selectById(pictureId);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR);

        if (oldPicture.getReviewStatus().equals(reviewStatus)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "不能重复审批");
        }

        Picture newPicture = new Picture();
        BeanUtil.copyProperties(oldPicture, newPicture);
        newPicture.setReviewStatus(reviewStatus);
        newPicture.setReviewTime(oldPicture.getReviewTime());
        newPicture.setReviewMessage(pictureReviewRequest.getReviewMessage());
        newPicture.setReviewerId(loginUser.getId());
        newPicture.setReviewTime(new Date());
        int i = pictureMapper.updateById(newPicture);
        return i > 0;
    }

    /**
     * 填充图片审核参数
     *
     * @param picture   图片对象
     * @param loginUser 当前登录用户
     */
    @Override
    public void fillReviewParams(Picture picture, User loginUser) {
        if (Objects.equals(loginUser.getUserRole(), ADMIN_ROLE)) {
            // 管理员自动过审
            picture.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            picture.setReviewerId(loginUser.getId());
            picture.setReviewMessage("管理员自动过审");
            picture.setReviewTime(new Date());

        } else {
            // 非管理员，创建或编辑都要改为待审核
            picture.setReviewStatus(PictureReviewStatusEnum.REVIEWING.getValue());
        }
    }

    /**
     * 根据ID获取图片视图对象
     *
     * @param id 图片ID
     * @return 图片视图对象
     */
    @Override
    public PictureVo getPicVo(Long id) {
        ThrowUtils.throwIf(id == null, ErrorCode.NOT_FOUND_ERROR);

        Picture picture = pictureMapper.selectById(id);

        return getPictureVO(picture);
    }

    /**
     * 校验图片参数
     *
     * @param picture 图片对象
     */
    @Override
    public void validPicture(Picture picture) {
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        Long id = picture.getId();
        if (id == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        if (StringUtils.isNotBlank(picture.getName()) && picture.getName().length() > 128) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片名过长");
        }
        if (StringUtils.isNotBlank(picture.getIntroduction()) && picture.getIntroduction().length() > 512) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "简介过长");
        }
        if (StringUtils.isNotBlank(picture.getUrl()) && picture.getUrl().length() > 512) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "图片url过长");
        }
    }

    /**
     * 构建图片查询条件
     *
     * @param pictureQueryRequest 图片查询请求
     * @return 查询条件包装器
     */
    @Override
    public QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest) {
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        if (pictureQueryRequest == null) {
            return queryWrapper;
        }
        // 从对象中取值
        Long id = pictureQueryRequest.getId();
        String name = pictureQueryRequest.getName();
        String introduction = pictureQueryRequest.getIntroduction();
        String category = pictureQueryRequest.getCategory();
        List<String> tags = pictureQueryRequest.getTags();
        Long picSize = pictureQueryRequest.getPicSize();
        Integer picWidth = pictureQueryRequest.getPicWidth();
        Integer picHeight = pictureQueryRequest.getPicHeight();
        Double picScale = pictureQueryRequest.getPicScale();
        String picFormat = pictureQueryRequest.getPicFormat();
        String searchText = pictureQueryRequest.getSearchText();
        Long userId = pictureQueryRequest.getUserId();
        Integer reviewStatus = pictureQueryRequest.getReviewStatus();
        String reviewMessage = pictureQueryRequest.getReviewMessage();
        Long reviewerId = pictureQueryRequest.getReviewerId();
        boolean flag = pictureQueryRequest.isFlag();
        Date beginTime = pictureQueryRequest.getBeginTime();
        Date endTime = pictureQueryRequest.getEndTime();
        // 从多字段中搜索
        if (StrUtil.isNotBlank(searchText)) {
            // 需要拼接查询条件
            queryWrapper.and(qw -> qw.like("name", searchText)
                    .or()
                    .like("introduction", searchText)
            );
        }
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "user_id", userId);
        queryWrapper.like(StrUtil.isNotBlank(name), "name", name);
        queryWrapper.like(StrUtil.isNotBlank(introduction), "introduction", introduction);
        queryWrapper.like(StrUtil.isNotBlank(picFormat), "pic_format", picFormat);
        queryWrapper.eq(StrUtil.isNotBlank(category), "category", category);
        queryWrapper.eq(ObjUtil.isNotEmpty(picWidth), "pic_width", picWidth);
        queryWrapper.eq(ObjUtil.isNotEmpty(picHeight), "pic_height", picHeight);
        queryWrapper.eq(ObjUtil.isNotEmpty(picSize), "pic_size", picSize);
        queryWrapper.eq(ObjUtil.isNotEmpty(picScale), "pic_scale", picScale);
        queryWrapper.eq(ObjUtil.isNotEmpty(reviewStatus), "review_status", reviewStatus);
        queryWrapper.like(ObjUtil.isNotEmpty(reviewMessage), "review_message", reviewMessage);
        queryWrapper.eq(ObjUtil.isNotEmpty(reviewerId), "reviewer_id", reviewerId);
        queryWrapper.isNull(flag, "space_id");
        queryWrapper.le(ObjUtil.isNotEmpty(endTime), "create_time", endTime);
        queryWrapper.ge(ObjUtil.isNotEmpty(beginTime), "create_time", beginTime);
        // JSON 数组查询
        if (CollUtil.isNotEmpty(tags)) {
            for (String tag : tags) {
                queryWrapper.like("tags", "\"" + tag + "\"");
            }
        }
        // 排序
        queryWrapper.orderByDesc("create_time");
        return queryWrapper;
    }

    /**
     * 将图片对象转换为图片视图对象
     *
     * @param picture 图片对象
     * @return 图片视图对象
     */
    @Override
    public PictureVo getPictureVO(Picture picture) {
        // 对象转封装类
        PictureVo pictureVO = PictureVo.toPictureVo(picture);
        // 关联查询用户信息
        Long userId = picture.getUserId();
        if (userId != null && userId > 0) {
            User user = userService.getById(userId);
            UserVo userVo = new UserVo();
            BeanUtils.copyProperties(user, userVo);
            pictureVO.setUser(userVo);
        }
        return pictureVO;
    }

    /**
     * 批量上传图片（从必应搜索结果中抓取）
     *
     * @param pictureUploadByBatchRequest 批量上传请求
     * @param loginUser                   当前登录用户
     * @return 成功上传的图片数量
     */
    @Override
    public Integer uploadPictureByBatch(PictureUploadByBatchRequest pictureUploadByBatchRequest, User loginUser) {
        String searchText = pictureUploadByBatchRequest.getSearchText();
        // 格式化数量
        Integer count = pictureUploadByBatchRequest.getCount();
        ThrowUtils.throwIf(count > 30, ErrorCode.PARAMS_ERROR, "最多 30 条");
        // 要抓取的地址
        String fetchUrl = String.format("https://cn.bing.com/images/async?q=%s&mmasync=1", searchText);
        String namePrefix = pictureUploadByBatchRequest.getNamePrefix();
        Document document;
        try {
            document = Jsoup.connect(fetchUrl).get();
        } catch (IOException e) {
            log.error("获取页面失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取页面失败");
        }
        Element div = document.getElementsByClass("dgControl").first();
        if (ObjUtil.isNull(div)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取元素失败");
        }
        Elements imgElementList = div.select("img.mimg");
        int uploadCount = 1;
        for (Element imgElement : imgElementList) {
            String fileUrl = imgElement.attr("src");
            if (StrUtil.isBlank(fileUrl)) {
                log.info("当前链接为空，已跳过: {}", fileUrl);
                continue;
            }
            // 处理图片上传地址，防止出现转义问题
            int questionMarkIndex = fileUrl.indexOf("?");
            if (questionMarkIndex > -1) {
                fileUrl = fileUrl.substring(0, questionMarkIndex);
            }
            // 上传图片
            try {
                PictureVo pictureVO = this.uploadPicture(fileUrl, namePrefix + uploadCount, loginUser);
                log.info("图片上传成功, id = {}", pictureVO.getId());
                uploadCount++;
            } catch (Exception e) {
                log.error("图片上传失败", e);
                continue;
            }
            if (uploadCount > count) {
                break;
            }
        }
        return uploadCount - 1;
    }

    /**
     * 异步清理图片文件（包括原图和缩略图）
     *
     * @param oldPicture 旧图片对象
     */
    @Async
    @Override
    public void clearPictureFile(Picture oldPicture) {
        // 判断该图片是否被多条记录使用
        Picture picture = pictureMapper.selectById(oldPicture.getId());
        String pictureUrl = picture.getUrl();
        String pictureOriginUrl = picture.getOriginUrl();
        String pictureThumbnailUrl = picture.getThumbnailUrl();
        long count = this.lambdaQuery()
                .eq(Picture::getUrl, pictureUrl)
                .count();
        // 有不止一条记录用到了该图片，不清理
        if (count > 1) {
            return;
        }
        //只能传key
        if (StringUtils.isNotBlank(pictureUrl)) {
            cosManager.deleteObject(UrlParser.getAfterCom(pictureUrl));
        }
        if (StringUtils.isNotBlank(pictureOriginUrl)) {
            cosManager.deleteObject(UrlParser.getAfterCom(pictureOriginUrl));
        }
        // 清理缩略图
        if (StrUtil.isNotBlank(pictureThumbnailUrl)) {
            cosManager.deleteObject(UrlParser.getAfterCom(pictureThumbnailUrl));
        }
    }

    @Override
    public void batchEditPicture(PictureEditByBatchRequest pictureEditByBatchRequest, User loginUser) {
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(pictureEditByBatchRequest == null, ErrorCode.PARAMS_ERROR);

        Long userId = loginUser.getId();
        String category = pictureEditByBatchRequest.getCategory();
        Long spaceId = pictureEditByBatchRequest.getSpaceId();
        Space space = spaceMapper.selectById(spaceId);
        if (space.getSpaceType().equals(SpaceTypeEnum.TEAM.getValue())) {
            spaceUserService.checkUserPremission(spaceId, loginUser, SpaceRoleEnum.EDITOR.getValue());
        } else {
            if (!Objects.equals(space.getUserId(), userId)) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
            }
        }
        String tags = JSONUtil.toJsonStr(pictureEditByBatchRequest.getTags());
        List<Long> pictureIdList = pictureEditByBatchRequest.getPictureIdList();
        if (StrUtil.isBlank(category) || StrUtil.isBlank(tags)) {
            return;
        }


        List<Picture> list = this.lambdaQuery()
                .select(Picture::getId, Picture::getSpaceId)
                .eq(Picture::getSpaceId, spaceId)
                .in(Picture::getId, pictureIdList)
                .list();

        list.forEach(picture -> {
            picture.setCategory(category);
            picture.setTags(tags);
        });
        pictureMapper.updateById(list);
    }

    @Override
    public CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest, User loginUser) {
        // 获取图片信息
        Long pictureId = createPictureOutPaintingTaskRequest.getPictureId();
        Picture picture = Optional.ofNullable(this.getById(pictureId))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND_ERROR));
        // 权限校验
        if (!picture.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 构造请求参数
        CreateOutPaintingTaskRequest taskRequest = new CreateOutPaintingTaskRequest();
        CreateOutPaintingTaskRequest.Input input = new CreateOutPaintingTaskRequest.Input();
        input.setImageUrl(picture.getUrl());
        taskRequest.setInput(input);
        BeanUtil.copyProperties(createPictureOutPaintingTaskRequest, taskRequest);
        // 创建任务
        return aliYunAiApi.createOutPaintingTask(taskRequest);
    }

    /**
     * 对字符串进行压缩（用于Redis缓存键压缩）
     *
     * @param str 要压缩的字符串
     * @return 压缩后的Base64字符串
     */
    private String compress(String str) {
        // 使用Hutool压缩
        try {
            byte[] compressed = ZipUtil.gzip(str, String.valueOf(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(compressed);
        } catch (Exception e) {
            throw new RuntimeException("Hutool压缩失败", e);
        }
    }

    /**
     * 解压缩字符串
     *
     * @param compressedStr 压缩的Base64字符串
     * @return 解压缩后的原始字符串
     */
    private String decompress(String compressedStr) {
        try {
            byte[] compressed = Base64.getDecoder().decode(compressedStr);
            return ZipUtil.unGzip(compressed, String.valueOf(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new RuntimeException("Hutool解压缩失败", e);
        }
    }

}




