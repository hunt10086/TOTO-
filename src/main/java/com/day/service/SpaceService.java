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


    void validSpace(Space space, boolean add);

    void fillSpaceBySpaceLevel(Space space);

    boolean createSpace(SpaceAddRequest spaceAddRequest, User user);

    boolean updateSpace(SpaceUpdateRequest spaceUpdateRequest, User user);

    boolean editSpace(SpaceEditRequest spaceEditRequest, User user);

    boolean deleteSpace(Long spaceId, User user);

    QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest);
}
