package com.day.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.day.domain.Picture;
import com.day.domain.Space;
import com.baomidou.mybatisplus.extension.service.IService;
import com.day.domain.User;
import com.day.domain.request.space.SpaceAddRequest;
import com.day.domain.request.space.SpaceEditRequest;
import com.day.domain.request.space.SpaceQueryRequest;
import com.day.domain.request.space.SpaceUpdateRequest;
import com.day.domain.vo.SpaceVO;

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
    boolean createSpace(SpaceAddRequest spaceAddRequest, User user);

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
     *
     * @param spaceQueryRequest 空间查询请求
     * @return 查询条件包装器
     */
    QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest);
}
