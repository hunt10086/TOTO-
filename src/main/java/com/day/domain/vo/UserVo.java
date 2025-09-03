package com.day.domain.vo;

import com.day.domain.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.beans.BeanUtils;

import java.util.Date;

/**
 * @Author daylight
 * @Date 2025/7/26 15:51
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserVo {
    /**
     * id
     */
    private Long id;
    /**
     * 账号
     */
    private String userAccount;
    /**
     * 用户昵称
     */
    private String userName;

    /**
     * 用户头像
     */
    private String userAvatar;

    /**
     * 用户简介
     */
    private String userProfile;

    /**
     * 用户角色：user/admin
     */
    private String userRole;

    /**
     * 编辑时间
     */
    private Date editTime;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     *  是否是会员
     */
    private Integer isVip;

    /**
     * 封装类转对象
     *
     * @param userVo
     * @return
     */
    public static User voToObj(UserVo userVo) {
        if (userVo == null) {
            return null;
        }
        User user = new User();
        BeanUtils.copyProperties(userVo, user);
        return user;
    }

    /**
     * 对象转封装类
     *
     * @param user
     * @return
     */
    public static UserVo objToVo(User user) {
        if (user == null) {
            return null;
        }
        UserVo userVO = new UserVo();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }


}
