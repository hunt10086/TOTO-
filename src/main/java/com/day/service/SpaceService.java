package com.day.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.day.domain.Space;
import com.day.domain.User;
import com.day.domain.request.space.SpaceAddRequest;
import com.day.domain.request.space.SpaceEditRequest;
import com.day.domain.request.space.SpaceQueryRequest;
import com.day.domain.request.space.SpaceUpdateRequest;

/**
* @author 666
* @description 针对表【space(空间)】的数据库操作Service
* @createDate 2025-08-04 14:17:57
*/
public interface SpaceService extends IService<Space> {


    /**
     * 校验空间参数
     *
     * @param space 空间对象
     * @param add   是否为新增操作
     */
    void validSpace(Space space, boolean add);

    /**
     * 根据空间级别填充空间配置
     *
     * @param space 空间对象
     */
    void fillSpaceBySpaceLevel(Space space);

    /**
     * 创建空间
     *
     * @param spaceAddRequest 空间创建请求
     * @param user            当前用户
     * @return 创建是否成功
     */
    boolean createSpace(SpaceAddRequest spaceAddRequest, User user) throws InterruptedException;

    /**
     * 更新空间
     *
     * @param spaceUpdateRequest 空间更新请求
     * @param user              当前用户
     * @return 更新是否成功
     */
    boolean updateSpace(SpaceUpdateRequest spaceUpdateRequest, User user);

    /**
     * 编辑空间
     *
     * @param spaceEditRequest 空间编辑请求
     * @param user             当前用户
     * @return 编辑是否成功
     */
    boolean editSpace(SpaceEditRequest spaceEditRequest, User user);

    /**
     * 删除空间
     *
     * @param spaceId 空间ID
     * @param user    当前用户
     * @return 删除是否成功
     */
    boolean deleteSpace(Long spaceId, User user);

    /**
     * 构建空间查询条件
     * <p>

     * 该方法根据传入的空间查询请求参数，动态构建数据库查询条件包装器。
     * 支持多种查询条件的组合，包括但不限于名称、状态、创建时间等字段的筛选。
     * </p>
     *
     * @param spaceQueryRequest 空间查询请求对象，包含所有可能的查询参数
     * @return 查询条件包装器
     */
    QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest);

/**
 * 检查用户对空间权限的方法
 * @param loginUser 当前登录的用户对象，包含用户相关信息和权限
 * @param space 需要检查权限的空间对象，包含空间相关信息和访问控制规则
 */
    void checkSpaceAuth(User loginUser, Space space);
}
