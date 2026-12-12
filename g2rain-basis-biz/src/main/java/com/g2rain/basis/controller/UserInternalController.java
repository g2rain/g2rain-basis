package com.g2rain.basis.controller;

import com.g2rain.basis.api.UserInternalApi;
import com.g2rain.basis.dto.UserSelectDto;
import com.g2rain.basis.service.LoginTokenService;
import com.g2rain.basis.service.UserService;
import com.g2rain.basis.vo.UserPrincipalVo;
import com.g2rain.basis.vo.UserVo;
import com.g2rain.common.exception.SystemErrorCode;
import com.g2rain.common.model.Result;
import com.g2rain.common.utils.Asserts;
import com.g2rain.common.web.PrincipalContextHolder;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户内部控制器。
 */
@RestController
@RequestMapping("/internal/user")
public class UserInternalController implements UserInternalApi {

    @Resource(name = "userServiceImpl")
    private UserService userService;

    @Resource(name = "loginTokenServiceImpl")
    private LoginTokenService loginTokenService;

    @Override
    public Result<List<UserVo>> selectListWithoutIsolation(UserSelectDto selectDto) {
        return Result.success(userService.selectListWithoutIsolation(selectDto));
    }

    @Override
    public Result<UserPrincipalVo> principal(Long organId, Long userId, String applicationCode) {
        Asserts.isTrue(PrincipalContextHolder.isBackEnd(), SystemErrorCode.UNAUTHORIZED, "principal");
        return Result.success(loginTokenService.resolvePrincipal(organId, userId, applicationCode));
    }
}
