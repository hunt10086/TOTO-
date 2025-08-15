package com.day.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.day.Enum.SpaceRoleEnum;
import com.day.domain.Space;
import com.day.domain.SpaceUser;
import com.day.domain.User;
import com.day.domain.request.spaceuser.SpaceUserAddRequest;
import com.day.domain.request.spaceuser.SpaceUserDeleteRequest;
import com.day.domain.request.spaceuser.SpaceUserQueryRequest;
import com.day.domain.request.spaceuser.SpaceUserUpdateRequest;
import com.day.domain.vo.SpaceUserVO;
import com.day.domain.vo.SpaceVO;
import com.day.domain.vo.UserVo;
import com.day.exception.BusinessException;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.mapper.SpaceMapper;
import com.day.mapper.SpaceUserMapper;
import com.day.mapper.UserMapper;
import com.day.service.SpaceUserService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.day.constant.SpaceUserConstant.SPACE_USER_ADMIN;
import static com.day.constant.SpaceUserConstant.SPACE_USER_VIEWER;

/**
 * @author 666
 * @description 针对表【space_user(空间用户关联)】的数据库操作Service实现
 * @createDate 2025-08-14 14:46:08
 */
@Service
public class SpaceUserServiceImpl extends ServiceImpl<SpaceUserMapper, SpaceUser>
        implements SpaceUserService {

    @Resource
    private UserMapper userMapper;

    @Resource
    private SpaceUserMapper spaceUserMapper;

    @Resource
    private SpaceMapper spaceMapper;

    @Override
    public boolean addUserToSpace(SpaceUserAddRequest spaceUserAddRequest, User user) {
        Long spaceId = spaceUserAddRequest.getSpaceId();
        Long addUserId = spaceUserAddRequest.getUserId();
        User addUser = userMapper.selectById(addUserId);
        ThrowUtils.throwIf(addUser == null, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        this.checkUserPremission(spaceId, user, SPACE_USER_ADMIN);
        SpaceUser spaceUser = new SpaceUser();
        BeanUtil.copyProperties(spaceUserAddRequest, spaceUser);
        spaceUser.setSpaceRole(SPACE_USER_VIEWER);
        return spaceUserMapper.insert(spaceUser) > 0;
    }

    @Override
    public boolean deleteUserFromSpace(SpaceUserDeleteRequest spaceUserDeleteRequest, User user) {
        ThrowUtils.throwIf(spaceUserDeleteRequest == null, ErrorCode.PARAMS_ERROR);
        Long spaceId = spaceUserDeleteRequest.getSpaceId();
        this.checkUserPremission(spaceId, user, SPACE_USER_ADMIN);
        return spaceUserMapper.deleteById(spaceUserDeleteRequest.getId()) > 0;
    }

    @Override
    public boolean updateUserSpaceRole(SpaceUserUpdateRequest spaceUserUpdateRequest, User user) {
        ThrowUtils.throwIf(spaceUserUpdateRequest == null, ErrorCode.PARAMS_ERROR);
        Long id = spaceUserUpdateRequest.getId();
        SpaceUser spaceUser = spaceUserMapper.selectById(id);
        ThrowUtils.throwIf(spaceUser == null, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        SpaceRoleEnum spaceRoleEnum = SpaceRoleEnum.getEnumByValue(spaceUser.getSpaceRole());
        if (spaceRoleEnum == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "权限不存在");
        }
        if (spaceUserUpdateRequest.getSpaceRole().equals(SPACE_USER_ADMIN)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "不能将用户设为管理员");
        }
        this.checkUserPremission(spaceUser.getSpaceId(), user, SPACE_USER_ADMIN);
        spaceUser.setSpaceRole(spaceUserUpdateRequest.getSpaceRole());
        return spaceUserMapper.updateById(spaceUser) > 0;
    }

    @Override
    public List<SpaceUserVO> getSpaceUserList(SpaceUserQueryRequest spaceUserQueryRequest, User user) {
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);
        QueryWrapper<SpaceUser> queryWrapper = this.getQueryWrapper(spaceUserQueryRequest);
        return spaceUserMapper.selectList(queryWrapper)
                .stream()
                .map(SpaceUserVO::objToVo)
                .peek(spaceUserVO -> {
                    spaceUserVO.setUser(UserVo.objToVo(userMapper.selectById(spaceUserVO.getUserId())));
                    spaceUserVO.setSpace(SpaceVO.objToVo(spaceMapper.selectById(spaceUserVO.getSpaceId())));
                })
                .collect(Collectors.toList());
    }

    @Override
    public QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest) {
        QueryWrapper<SpaceUser> queryWrapper = new QueryWrapper<>();
        if (spaceUserQueryRequest == null) {
            return queryWrapper;
        }
        // 从对象中取值
        Long id = spaceUserQueryRequest.getId();
        Long spaceId = spaceUserQueryRequest.getSpaceId();
        Long userId = spaceUserQueryRequest.getUserId();
        String spaceRole = spaceUserQueryRequest.getSpaceRole();
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceId), "space_id", spaceId);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "user_id", userId);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceRole), "space_role", spaceRole);
        return queryWrapper;
    }

    @Override
    public boolean canEdit(Long userId, Long spaceId){
        String spaceRole = this.lambdaQuery()
                .eq(SpaceUser::getSpaceId, spaceId)
                .eq(SpaceUser::getUserId, userId)
                .one()
                .getSpaceRole();
        SpaceRoleEnum spaceRoleEnum = SpaceRoleEnum.getEnumByValue(spaceRole);
        if (spaceRoleEnum != null && spaceRoleEnum.getNumber() < SpaceRoleEnum.EDITOR.getNumber()) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        return true;
    }


    @Override
    public boolean checkUserPremission(Long spaceId, User user, String spaceRole) {
        Space space = spaceMapper.selectById(spaceId);
        if (space == null || user == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        SpaceUser spaceUser = this.lambdaQuery()
                .eq(SpaceUser::getSpaceId, spaceId)
                .eq(SpaceUser::getUserId, user.getId())
                .one();
        ThrowUtils.throwIf(spaceUser == null, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        if (Objects.requireNonNull(SpaceRoleEnum.getEnumByValue(spaceUser.getSpaceRole())).getNumber()
                < Objects.requireNonNull(SpaceRoleEnum.getEnumByValue(spaceRole)).getNumber()) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        return true;
    }

}



