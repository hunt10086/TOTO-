package com.day.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.day.domain.SpaceUser;
import com.day.domain.User;
import com.day.domain.request.spaceuser.SpaceUserAddRequest;
import com.day.domain.request.spaceuser.SpaceUserDeleteRequest;
import com.day.domain.request.spaceuser.SpaceUserQueryRequest;
import com.day.domain.request.spaceuser.SpaceUserUpdateRequest;
import com.day.domain.vo.SpaceUserVO;

import java.util.List;

/**
* @author 666
* @description 针对表【space_user(空间用户关联)】的数据库操作Service
* @createDate 2025-08-14 14:46:08
*/
public interface SpaceUserService extends IService<SpaceUser> {


/**
 * 向空间添加用户的方法
 *
 * @param spaceUserAddRequest 包含空间添加用户请求信息的对象，如空间ID、用户ID等
 * @param user 需要添加到空间的用户对象
 * @return 返回一个布尔值，表示用户是否成功添加到空间
 */
    boolean addUserToSpace(SpaceUserAddRequest spaceUserAddRequest, User user);

/**
 * 从空间中删除用户的方法
 * @param spaceUserDeleteRequest 包含删除用户所需信息的请求对象，如空间ID、用户ID等
 * @param user 执行删除操作的用户对象，用于权限验证
 * @return 删除操作是否成功执行，返回true表示成功，false表示失败
 */
    boolean deleteUserFromSpace(SpaceUserDeleteRequest spaceUserDeleteRequest, User user);

/**
 * 更新用户在空间中的角色
 * @param spaceUserUpdateRequest 包含空间用户更新请求信息的对象，如空间ID、用户ID和新角色等
 * @param user 需要更新角色的用户对象
 * @return 更新操作是否成功，true表示成功，false表示失败
 */
    boolean updateUserSpaceRole(SpaceUserUpdateRequest spaceUserUpdateRequest, User user);

/**
 * 获取空间用户列表的方法
 *
 * @param spaceUserQueryRequest 空间用户查询请求对象，包含查询条件参数
 * @param user 当前登录用户对象，用于权限验证
 * @return 返回空间用户列表，返回类型为SpaceUserVO的List集合
 */
    List<SpaceUserVO> getSpaceUserList(SpaceUserQueryRequest spaceUserQueryRequest, User user);

/**
 * 根据查询请求条件构建QueryWrapper对象
 * @param spaceUserQueryRequest 查询请求对象，包含查询条件
 * @return QueryWrapper<SpaceUser> 构建好的查询条件包装器，用于数据库查询
 */
    QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest);

/**
 * 判断用户是否有权限编辑指定空间
 *
 * @param userId 用户的唯一标识符
 * @param spaceId 空间的唯一标识符
 * @return 如果用户有编辑权限返回true，否则返回false
 */
    boolean canEdit(Long userId, Long spaceId);

/**
 * 检查用户在指定空间中的权限
 *
 * @param spaceId 空间ID，用于标识特定的空间
 * @param user 需要检查权限的用户对象
 * @param spaceRole 用户在空间中的角色信息
 * @return 返回一个布尔值，表示用户是否拥有相应权限
 */
    boolean checkUserPremission(Long spaceId, User user, String spaceRole);
}
