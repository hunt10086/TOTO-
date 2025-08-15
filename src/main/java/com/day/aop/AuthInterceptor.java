package com.day.aop;

import com.day.Enum.UserRoleEnum;
import com.day.annotion.AuthCheck;
import com.day.domain.User;
import com.day.exception.BusinessException;
import com.day.exception.ErrorCode;
import com.day.mapper.SpaceUserMapper;
import com.day.service.SpaceUserService;
import com.day.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * @Author daylight
 * @Date 2025/7/26 18:21
 */
@Aspect
@Component
public class AuthInterceptor {

    @Resource
    private UserService userService;

    @Resource
    private SpaceUserMapper spaceUserMapper;

    @Resource
    private SpaceUserService spaceUserService;


    /**
     * 执行拦截
     *
     * @param joinPoint 切入点
     * @param authCheck 权限校验注解
     */
    @Around("@annotation(authCheck)")
    public Object doInterceptor(ProceedingJoinPoint joinPoint, AuthCheck authCheck) throws Throwable {
        String mustRole = authCheck.mustRole();
        RequestAttributes requestAttributes = RequestContextHolder.currentRequestAttributes();
        HttpServletRequest request = ((ServletRequestAttributes) requestAttributes).getRequest();
        // 当前登录用户
        User loginUser = userService.getCurrentUser(request);
        UserRoleEnum mustRoleEnum = UserRoleEnum.getEnumByValue(mustRole);
        // 不需要权限，放行
        if (mustRoleEnum == null) {
            return joinPoint.proceed();
        }
        // 以下为：必须有该权限才通过
        // 获取当前用户具有的权限
        UserRoleEnum userRoleEnum = UserRoleEnum.getEnumByValue(loginUser.getUserRole());
        // 没有权限，拒绝
        if (userRoleEnum == null) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 要求必须有管理员权限，但用户没有管理员权限，拒绝
        if (UserRoleEnum.ADMIN.equals(mustRoleEnum) && !UserRoleEnum.ADMIN.equals(userRoleEnum)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 通过权限校验，放行
        return joinPoint.proceed();
    }

//    /**
//     * 环绕拦截器，用于检查用户是否有权限访问特定空间
//     * 该方法会检查传入的空间参数，验证用户是否具有所需的权限级别
//     *
//     * @param joinPoint 连接点，用于获取方法参数和执行目标方法
//     * @param authCheck 注解对象，包含所需的权限级别信息
//     * @return 目标方法的执行结果
//     * @throws Throwable 如果没有权限或发生其他异常
//     */
//    @Around("@annotation(authCheck)")
//    public Object spaceInterceptor(ProceedingJoinPoint joinPoint, AuthCheck authCheck) throws Throwable {
//        // 从注解中获取必须的角色级别
//        String mustRole = authCheck.mustPermission();
//        // 获取方法参数中的空间对象
//        Space space = (Space) joinPoint.getArgs()[0];
//        User user = (User) joinPoint.getArgs()[1];
//        // 查询空间对应的用户信息
//        SpaceUser spaceUser = spaceUserService
//                .lambdaQuery()
//                .eq(SpaceUser::getSpaceId, space.getId())
//                .eq(SpaceUser::getUserId, user.getId()).one();
//        // 如果空间用户不存在，抛出参数错误异常
//        if (spaceUser == null) {
//            throw new BusinessException(ErrorCode.PARAMS_ERROR);
//        }
//        // 获取用户的空间角色枚举
//        SpaceRoleEnum spaceRoleEnum = SpaceRoleEnum.getEnumByValue(spaceUser.getSpaceRole());
//
//        // 检查用户角色是否有效，以及用户角色级别是否小于所需角色级别
//        if (spaceRoleEnum == null || spaceRoleEnum.getNumber() < Objects.requireNonNull(SpaceRoleEnum.getEnumByValue(mustRole)).getNumber()) {
//            // 如果权限不足，抛出无权限异常
//            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
//        }
//        // 权限检查通过，继续执行目标方法
//        return joinPoint.proceed();
//    }
}
