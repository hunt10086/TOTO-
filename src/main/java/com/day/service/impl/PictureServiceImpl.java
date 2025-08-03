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
import com.day.domain.Picture;
import com.day.domain.User;
import com.day.domain.request.picture.*;
import com.day.domain.request.file.UploadPictureResult;
import com.day.domain.vo.PictureVo;
import com.day.domain.vo.UserVo;
import com.day.exception.BusinessException;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.manager.CosManager;
import com.day.manager.upload.PictureUploadTemplate;
import com.day.mapper.PictureMapper;
import com.day.service.PictureService;
import com.day.service.UserService;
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
    private UserService userService;

    @Resource
    private UrlPictureUpload urlPictureUpload;

    @Resource
    private FilePictureUpload filePictureUpload;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private CosManager cosManager;

    @Override
    public PictureVo uploadPicture(Object inputSource, Long id, User loginUser) {
        ThrowUtils.throwIf(inputSource == null, ErrorCode.OPERATION_ERROR, "图片为空");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        //判断是新增图片还是修改图片
        if (id != null) {
            boolean flag = this.lambdaQuery().eq(Picture::getId, id).exists();
            ThrowUtils.throwIf(!flag, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        }

        //上传图片
        //根据用户id划分目录
        String path = String.format("public/%s", loginUser.getId());
        PictureUploadTemplate pictureUploadTemplate = filePictureUpload;
        if (inputSource instanceof String) {
            pictureUploadTemplate = urlPictureUpload;
        }
        UploadPictureResult uploadPictureResult = pictureUploadTemplate.uploadPicture(inputSource, path);

        //创建图片
        Picture picture = new Picture();
        picture.setUrl(uploadPictureResult.getUrl());
        picture.setThumbnailUrl(uploadPictureResult.getThumbnailUrl());
        picture.setName(uploadPictureResult.getPicName());
        picture.setPicSize(uploadPictureResult.getPicSize());
        picture.setPicHeight(uploadPictureResult.getPicHeight());
        picture.setPicWidth(uploadPictureResult.getPicWidth());
        picture.setPicFormat(uploadPictureResult.getPicFormat());
        picture.setPicScale(uploadPictureResult.getPicScale());
        picture.setUserId(loginUser.getId());
        this.fillReviewParams(picture, loginUser);

        if (id != null) {
            picture.setId(id);
            picture.setEditTime(new Date());
            this.clearPictureFile(picture);
        }
        boolean res = this.saveOrUpdate(picture);
        ThrowUtils.throwIf(!res, ErrorCode.OPERATION_ERROR, "图片上传失败");
        return PictureVo.toPictureVo(picture);
    }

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
        this.fillReviewParams(picture, loginUser);

        boolean res = this.saveOrUpdate(picture);
        ThrowUtils.throwIf(!res, ErrorCode.OPERATION_ERROR, "图片上传失败");
        return PictureVo.toPictureVo(picture);
    }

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
        int i = pictureMapper.deleteById(picId);
        if(i>0){
            this.clearPictureFile(picture);
        }
        return i > 0;
    }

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

    @Override
    public boolean editPicture(PictureEditRequest pictureEditRequest, User user) {
        ThrowUtils.throwIf(pictureEditRequest == null, ErrorCode.NOT_FOUND_ERROR);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);
        Long id = pictureEditRequest.getId();
        ThrowUtils.throwIf(id == null, ErrorCode.NOT_FOUND_ERROR);
        Picture picture = pictureMapper.selectById(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        picture.setTags(JSONUtil.toJsonStr(pictureEditRequest.getTags()));
        BeanUtils.copyProperties(pictureEditRequest, picture);

        if (!Objects.equals(picture.getUserId(), user.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        this.validPicture(picture);
        picture.setEditTime(new Date());
        this.fillReviewParams(picture, user);
        int i = pictureMapper.updateById(picture);
        return i > 0;
    }

    @Override
    public Picture getPicture(Long id) {
        if (id == null || id < 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        return pictureMapper.selectById(id);
    }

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
        QueryWrapper<Picture> queryWrapper = this.getQueryWrapper(pictureQueryRequest);
        Page<Picture> page = new Page<>(count, pageSize);
        return pictureMapper.selectList(page, queryWrapper);
    }

    @Override
    public List<PictureVo> getPictureVoList(PictureQueryRequest pictureQueryRequest, User user) {
        ThrowUtils.throwIf(pictureQueryRequest == null, ErrorCode.NOT_FOUND_ERROR);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);

        int pageSize = pictureQueryRequest.getPageSize();
        int count = pictureQueryRequest.getCurrent();
        if(pageSize >=100) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        if (count < 1 || pageSize < 1) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        String json=JSONUtil.toJsonStr(pictureQueryRequest);
        String redisKey= REDIS_PICTURE+REDIS_PICTURE_LIST+compress(json);
        if(stringRedisTemplate.opsForValue().get(redisKey) != null) {
            return JSONUtil.toList(stringRedisTemplate.opsForValue().get(redisKey), PictureVo.class);
        }
        QueryWrapper<Picture> queryWrapper = this.getQueryWrapper(pictureQueryRequest);
        Page<Picture> page = new Page<>(count, pageSize);
        List<PictureVo> picVoList = new ArrayList<>();
        List<Picture> picList = pictureMapper.selectList(page, queryWrapper);
        picList.stream().map(this::getPictureVO).forEach(picVoList::add);
        int cacheExpireTime = 300+RandomUtil.randomInt(0,300);
        stringRedisTemplate.opsForValue().set(redisKey,JSONUtil.toJsonStr(picVoList),cacheExpireTime, TimeUnit.SECONDS);
        return picVoList;
    }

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

    @Override
    public PictureVo getPicVo(Long id) {
        ThrowUtils.throwIf(id == null, ErrorCode.NOT_FOUND_ERROR);

        Picture picture = pictureMapper.selectById(id);

        return getPictureVO(picture);
    }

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
        int uploadCount = 0;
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
            if (uploadCount >= count) {
                break;
            }
        }
        return uploadCount;
    }

    @Async
    @Override
    public void clearPictureFile(Picture oldPicture) {
        // 判断该图片是否被多条记录使用
        String pictureUrl = oldPicture.getUrl();
        long count = this.lambdaQuery()
                .eq(Picture::getUrl, pictureUrl)
                .count();
        // 有不止一条记录用到了该图片，不清理
        if (count > 1) {
            return;
        }
        // FIXME 注意，这里的 url 包含了域名，实际上只要传 key 值（存储路径）就够了
        cosManager.deleteObject(oldPicture.getUrl());
        // 清理缩略图
        String thumbnailUrl = oldPicture.getThumbnailUrl();
        if (StrUtil.isNotBlank(thumbnailUrl)) {
            cosManager.deleteObject(thumbnailUrl);
        }
    }

    /**
     * 对字符串进行压缩
     * @param str
     * @return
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

    // 使用Hutool解压缩
    private String decompress(String compressedStr) {
        try {
            byte[] compressed = Base64.getDecoder().decode(compressedStr);
            return ZipUtil.unGzip(compressed, String.valueOf(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new RuntimeException("Hutool解压缩失败", e);
        }
    }

}




