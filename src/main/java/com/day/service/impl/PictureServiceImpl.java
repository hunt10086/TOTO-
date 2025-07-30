package com.day.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.day.domain.Picture;
import com.day.domain.User;
import com.day.domain.request.picture.PictureEditRequest;
import com.day.domain.request.picture.PictureQueryRequest;
import com.day.domain.request.picture.PictureUpdateRequest;
import com.day.domain.request.file.UploadPictureResult;
import com.day.domain.vo.PictureVo;
import com.day.domain.vo.UserVo;
import com.day.exception.BusinessException;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.manager.FileManager;
import com.day.mapper.PictureMapper;
import com.day.service.PictureService;
import com.day.service.UserService;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import static com.day.constant.UserConstant.ADMIN_ROLE;

/**
 * @author 666
 * @description 针对表【picture(图片)】的数据库操作Service实现
 * @createDate 2025-07-28 15:05:18
 */
@Service
public class PictureServiceImpl extends ServiceImpl<PictureMapper, Picture>
        implements PictureService {

    @Resource
    private FileManager fileManager;

    @Resource
    private PictureMapper pictureMapper;

    @Resource
    private UserService userService;

    @Override
    public PictureVo uploadPicture(MultipartFile multipartFile, Long id, User loginUser) {
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        //判断是新增图片还是修改图片
        if (id != null) {
            boolean flag = this.lambdaQuery().eq(Picture::getId, id).exists();
            ThrowUtils.throwIf(!flag, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        }

        //上传图片
        //根据用户id划分目录
        String path = String.format("public/%s", loginUser.getId());
        UploadPictureResult uploadPictureResult = fileManager.uploadPicture(multipartFile, path);

        //创建图片
        Picture picture = new Picture();
        picture.setUrl(uploadPictureResult.getUrl());
        picture.setName(uploadPictureResult.getPicName());
        picture.setPicSize(uploadPictureResult.getPicSize());
        picture.setPicHeight(uploadPictureResult.getPicHeight());
        picture.setPicWidth(uploadPictureResult.getPicWidth());
        picture.setPicFormat(uploadPictureResult.getPicFormat());
        picture.setPicScale(uploadPictureResult.getPicScale());
        picture.setUserId(loginUser.getId());

        if (id != null) {
            picture.setId(id);
            picture.setEditTime(new Date());
        }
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
        Picture picture =pictureMapper.selectById(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        picture.setTags(JSONUtil.toJsonStr(pictureEditRequest.getTags()));
        BeanUtils.copyProperties(pictureEditRequest, picture);

        if (!Objects.equals(picture.getUserId(), user.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        this.validPicture(picture);
        picture.setEditTime(new Date());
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
        if (count < 1 || pageSize < 1) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        QueryWrapper<Picture> queryWrapper = this.getQueryWrapper(pictureQueryRequest);
        Page<Picture> page = new Page<>(count, pageSize);
        List<PictureVo> picVoList = new ArrayList<>();
        List<Picture> picList = pictureMapper.selectList(page, queryWrapper);
        picList.stream().map(this::getPictureVO).forEach(picVoList::add);
        return picVoList;
    }

    @Override
    public PictureVo getPicVo(Long id){
        ThrowUtils.throwIf(id==null,ErrorCode.NOT_FOUND_ERROR);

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
        // 从多字段中搜索
        if (StrUtil.isNotBlank(searchText)) {
            // 需要拼接查询条件
            queryWrapper.and(qw -> qw.like("name", searchText)
                    .or()
                    .like("introduction", searchText)
            );
        }
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "userId", userId);
        queryWrapper.like(StrUtil.isNotBlank(name), "name", name);
        queryWrapper.like(StrUtil.isNotBlank(introduction), "introduction", introduction);
        queryWrapper.like(StrUtil.isNotBlank(picFormat), "picFormat", picFormat);
        queryWrapper.eq(StrUtil.isNotBlank(category), "category", category);
        queryWrapper.eq(ObjUtil.isNotEmpty(picWidth), "picWidth", picWidth);
        queryWrapper.eq(ObjUtil.isNotEmpty(picHeight), "picHeight", picHeight);
        queryWrapper.eq(ObjUtil.isNotEmpty(picSize), "picSize", picSize);
        queryWrapper.eq(ObjUtil.isNotEmpty(picScale), "picScale", picScale);
        // JSON 数组查询
        if (CollUtil.isNotEmpty(tags)) {
            for (String tag : tags) {
                queryWrapper.like("tags", "\"" + tag + "\"");
            }
        }
        // 排序
        queryWrapper.orderByAsc("create_time");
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
}




