package com.day.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.day.Enum.SpaceLevelEnum;
import com.day.Enum.SpaceTypeEnum;
import com.day.domain.Picture;
import com.day.domain.Space;
import com.day.domain.SpaceUser;
import com.day.domain.User;
import com.day.domain.request.space.SpaceAddRequest;
import com.day.domain.request.space.SpaceEditRequest;
import com.day.domain.request.space.SpaceQueryRequest;
import com.day.domain.request.space.SpaceUpdateRequest;
import com.day.exception.BusinessException;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.mapper.PictureMapper;
import com.day.mapper.SpaceUserMapper;
import com.day.service.SpaceService;
import com.day.mapper.SpaceMapper;
import com.day.service.UserService;
import jakarta.annotation.Resource;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static com.day.constant.RedisConstant.REDIS_SPACE_LOCK;
import static com.day.constant.SpaceConstant.*;
import static com.day.constant.SpaceUserConstant.SPACE_USER_ADMIN;
import static com.day.constant.UserConstant.ADMIN_ROLE;

/**
 * @author 666
 * @description 针对表【space(空间)】的数据库操作Service实现
 * @createDate 2025-08-04 14:17:56
 */
@Service
public class SpaceServiceImpl extends ServiceImpl<SpaceMapper, Space>
        implements SpaceService {

    @Resource
    private RedissonClient redissonClient;

    @Resource
    private TransactionTemplate transactionTemplate;

    @Resource
    private PictureMapper pictureMapper;

    @Resource
    private UserService userService;

    @Resource
    private SpaceUserMapper spaceUserMapper;


    /**
     * 校验空间参数
     *
     * @param space 空间对象
     * @param add   是否为新增操作
     */
    @Override
    public void validSpace(Space space, boolean add) {
        ThrowUtils.throwIf(space == null, ErrorCode.PARAMS_ERROR);
        // 从对象中取值
        String spaceName = space.getSpaceName();
        Integer spaceLevel = space.getSpaceLevel();
        Integer spaceType = space.getSpaceType();
        SpaceTypeEnum spaceTypeEnum = SpaceTypeEnum.getEnumByValue(spaceType);
        SpaceLevelEnum spaceLevelEnum = SpaceLevelEnum.getEnumByValue(spaceLevel);
        // 要创建
        if (add) {
            if (StrUtil.isBlank(spaceName)) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间名称不能为空");
            }
            if (spaceLevel == null) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间级别不能为空");
            }
            if (spaceType == null) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间类型不能为空");
            }
        }
        // 修改数据时，如果要改空间级别
        if (spaceLevel != null && spaceLevelEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间级别不存在");
        }
        if (spaceTypeEnum == null && spaceType != null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间类型不存在");
        }
        if (StrUtil.isNotBlank(spaceName) && spaceName.length() > MAX_SPACE_NAME_LENGTH) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间名称过长");
        }
    }

    /**
     * 根据空间级别填充空间配置
     *
     * @param space 空间对象
     */
    @Override
    public void fillSpaceBySpaceLevel(Space space) {
        // 根据空间级别，自动填充限额
        SpaceLevelEnum spaceLevelEnum = SpaceLevelEnum.getEnumByValue(space.getSpaceLevel());
        if (spaceLevelEnum != null) {
            long maxSize = spaceLevelEnum.getMaxSize();
            if (space.getMaxSize() == null) {
                space.setMaxSize(maxSize);
            }
            long maxCount = spaceLevelEnum.getMaxCount();
            if (space.getMaxCount() == null) {
                space.setMaxCount(maxCount);
            }
        }
    }

    /**
     * 创建空间
     *
     * @param spaceAddRequest 空间创建请求
     * @param user            当前用户
     * @return 创建是否成功
     */
    @Override
    public boolean createSpace(SpaceAddRequest spaceAddRequest, User user) throws InterruptedException {
        ThrowUtils.throwIf(spaceAddRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);
        Space space = new Space();
        BeanUtil.copyProperties(spaceAddRequest, space);

        if (StringUtils.isEmpty(space.getSpaceName())) {
            space.setSpaceName("默认空间");
        }
        if (space.getSpaceType() == null) {
            space.setSpaceType(SpaceTypeEnum.PRIVATE.getValue());
        }
        fillSpaceBySpaceLevel(space);
        validSpace(space, true);
        long userId = user.getId();
        if (space.getSpaceLevel() != SpaceLevelEnum.COMMON.getValue() && !Objects.equals(user.getUserRole(), ADMIN_ROLE) && user.getIsVip() == 0) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限");
        }
        RLock lock = redissonClient.getLock(REDIS_SPACE_LOCK + userId);
        boolean flag = lock.tryLock(10, 30, TimeUnit.SECONDS);
        if (!flag) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        try {
            boolean exists = lambdaQuery()
                    .eq(Space::getUserId, userId)
                    .eq(Space::getSpaceType, space.getSpaceType())
                    .exists();
            if (exists) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR);
            }
            space.setUserId(userId);
            this.save(space);
            Long spaceId = this.lambdaQuery()
                    .eq(Space::getUserId, userId)
                    .eq(Space::getSpaceType, space.getSpaceType())
                    .one()
                    .getId();
            if (space.getSpaceType() == SpaceTypeEnum.TEAM.getValue()) {
                SpaceUser spaceUser = new SpaceUser();
                spaceUser.setSpaceId(spaceId);
                spaceUser.setUserId(userId);
                spaceUser.setSpaceRole(SPACE_USER_ADMIN);
                spaceUserMapper.insert(spaceUser);
            }
            return true;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "每种类型的空间只能创建一个");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 更新空间
     *
     * @param spaceUpdateRequest 空间更新请求
     * @param user               当前用户
     * @return 更新是否成功
     */
    @Override
    public boolean updateSpace(SpaceUpdateRequest spaceUpdateRequest, User user) {
        ThrowUtils.throwIf(spaceUpdateRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);
        Space oldSpace = lambdaQuery().eq(Space::getId, spaceUpdateRequest.getId()).one();
        ThrowUtils.throwIf(oldSpace == null, ErrorCode.PARAMS_ERROR);
        Space space = new Space();
        BeanUtil.copyProperties(spaceUpdateRequest, space);
        fillSpaceBySpaceLevel(space);
        this.validSpace(space, false);
        return this.updateById(space);
    }

    /**
     * 编辑空间
     *
     * @param spaceEditRequest 空间编辑请求
     * @param user             当前用户
     * @return 编辑是否成功
     */
    @Override
    public boolean editSpace(SpaceEditRequest spaceEditRequest, User user) {
        ThrowUtils.throwIf(spaceEditRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);

        Space oldSpace = lambdaQuery().eq(Space::getId, spaceEditRequest.getId()).one();
        ThrowUtils.throwIf(oldSpace == null, ErrorCode.PARAMS_ERROR);
        Space space = new Space();
        BeanUtil.copyProperties(spaceEditRequest, space);
        this.validSpace(space, false);
        return this.updateById(space);
    }

    /**
     * 删除空间
     *
     * @param spaceId 空间ID
     * @param user    当前用户
     * @return 删除是否成功
     */
    @Override
    public boolean deleteSpace(Long spaceId, User user) {
        ThrowUtils.throwIf(spaceId == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR);
        Space space = lambdaQuery().eq(Space::getId, spaceId).one();
        if (space == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        if (!space.getUserId().equals(user.getId()) && !user.getUserRole().equals(ADMIN_ROLE)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        Long id = space.getId();
        Boolean flag = transactionTemplate.execute(status -> {
            pictureMapper.delete(new QueryWrapper<Picture>().eq("space_id", id));
            this.removeById(spaceId);
            return true;
        });
        return Boolean.TRUE.equals(flag);
    }

    /**
     * 构建空间查询条件
     *
     * @param spaceQueryRequest 图片查询请求
     * @return 查询条件包装器
     */
    @Override
    public QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest) {
        QueryWrapper<Space> queryWrapper = new QueryWrapper<>();
        if (spaceQueryRequest == null) {
            return queryWrapper;
        }
        // 从对象中取值
        Long id = spaceQueryRequest.getId();
        Long userId = spaceQueryRequest.getUserId();
        String spaceName = spaceQueryRequest.getSpaceName();
        Integer spaceLevel = spaceQueryRequest.getSpaceLevel();
        Integer spaceType = spaceQueryRequest.getSpaceType();
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "user_id", userId);
        queryWrapper.like(ObjUtil.isNotEmpty(spaceName), "space_name", spaceName);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceLevel), "space_level", spaceLevel);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceType), "space_type", spaceType);
        // 排序
        queryWrapper.orderByDesc("create_time");
        return queryWrapper;
    }

    /**
     * 空间权限校验
     *
     * @param loginUser
     * @param space
     */
    @Override
    public void checkSpaceAuth(User loginUser, Space space) {
        // 仅本人或管理员可访问
        if (!space.getUserId().equals(loginUser.getId()) && !loginUser.getUserRole().equals(ADMIN_ROLE)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
    }
}




