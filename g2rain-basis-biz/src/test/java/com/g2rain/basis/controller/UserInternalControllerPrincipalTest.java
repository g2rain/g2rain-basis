package com.g2rain.basis.controller;

import com.g2rain.basis.service.LoginTokenService;
import com.g2rain.basis.vo.UserPrincipalVo;
import com.g2rain.common.exception.BusinessException;
import com.g2rain.common.exception.SystemErrorCode;
import com.g2rain.common.model.Result;
import com.g2rain.common.web.PrincipalContext;
import com.g2rain.common.web.PrincipalContextHolder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserInternalControllerPrincipalTest {

    private static final Long ORGAN_ID = 10L;
    private static final Long USER_ID = 1001L;
    private static final String APP_CODE = "g2rain-chat-shell";

    @Mock
    private LoginTokenService loginTokenService;

    private UserInternalController controller;

    @BeforeEach
    void setUp() {
        controller = new UserInternalController();
        ReflectionTestUtils.setField(controller, "loginTokenService", loginTokenService);
    }

    @Test
    void principal_nonBackend_shouldReject() {
        PrincipalContext context = PrincipalContext.of();
        context.setApplicationId(200L);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> PrincipalContextHolder.runWith(context,
                () -> controller.principal(ORGAN_ID, USER_ID, APP_CODE)));
        assertEquals(SystemErrorCode.UNAUTHORIZED.code(), ex.getErrorCode());
        verifyNoInteractions(loginTokenService);
    }

    @Test
    void principal_backend_shouldDelegate() throws Exception {
        UserPrincipalVo vo = new UserPrincipalVo();
        vo.setUserId(USER_ID);
        when(loginTokenService.resolvePrincipal(ORGAN_ID, USER_ID, APP_CODE)).thenReturn(vo);

        Result<UserPrincipalVo> result = PrincipalContextHolder.callWith(PrincipalContext.of(),
            () -> controller.principal(ORGAN_ID, USER_ID, APP_CODE));

        assertEquals(USER_ID, result.getData().getUserId());
        verify(loginTokenService).resolvePrincipal(ORGAN_ID, USER_ID, APP_CODE);
    }
}
