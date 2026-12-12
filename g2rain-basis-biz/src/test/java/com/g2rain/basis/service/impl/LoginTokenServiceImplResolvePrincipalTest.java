package com.g2rain.basis.service.impl;

import com.g2rain.basis.dao.PassportDao;
import com.g2rain.basis.dao.po.PassportPo;
import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.basis.enums.OrganStatus;
import com.g2rain.basis.enums.PassportStatus;
import com.g2rain.basis.service.ApplicationService;
import com.g2rain.basis.service.OrganService;
import com.g2rain.basis.service.UserService;
import com.g2rain.basis.vo.ApplicationVo;
import com.g2rain.basis.vo.OrganVo;
import com.g2rain.basis.vo.UserPrincipalVo;
import com.g2rain.basis.vo.UserVo;
import com.g2rain.common.enums.OrganType;
import com.g2rain.common.enums.SessionType;
import com.g2rain.common.exception.BusinessException;
import com.g2rain.common.exception.SystemErrorCode;
import com.g2rain.common.web.BasePrincipal;
import com.g2rain.common.web.PrincipalEnricher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginTokenServiceImplResolvePrincipalTest {

    private static final Long ORGAN_ID = 10L;
    private static final Long USER_ID = 1001L;
    private static final Long PASSPORT_ID = 501L;
    private static final Long APP_ID = 200L;
    private static final Long APP_ORGAN_ID = 1L;
    private static final String APP_CODE = "g2rain-chat-shell";

    @Mock
    private ApplicationService applicationService;
    @Mock
    private UserService userService;
    @Mock
    private PassportDao passportDao;
    @Mock
    private OrganService organService;
    @Mock
    private ApplicationEntryExaminer applicationEntryExaminer;

    private LoginTokenServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new LoginTokenServiceImpl();
        ReflectionTestUtils.setField(service, "applicationService", applicationService);
        ReflectionTestUtils.setField(service, "userService", userService);
        ReflectionTestUtils.setField(service, "passportDao", passportDao);
        ReflectionTestUtils.setField(service, "organService", organService);
        ReflectionTestUtils.setField(service, "applicationEntryExaminer", applicationEntryExaminer);
        service.setPrincipalEnrichers(List.of(new PrincipalEnricher() {
            @Override
            public void enrich(BasePrincipal principal) {
                principal.setDeptPath("/销售/华东");
            }
        }));
    }

    @Test
    void resolvePrincipal_success_shouldFillIdentityFields() {
        stubApplication();
        stubUser(ORGAN_ID);
        stubPassport(PassportStatus.NORMAL);
        stubOrgan(OrganStatus.ACTIVE);

        UserPrincipalVo vo = service.resolvePrincipal(ORGAN_ID, USER_ID, APP_ID);

        assertEquals(SessionType.USER, vo.getSessionType());
        assertEquals(PASSPORT_ID, vo.getPassportId());
        assertEquals(USER_ID, vo.getUserId());
        assertEquals("张三", vo.getName());
        assertTrue(vo.isAdminUser());
        assertEquals(ORGAN_ID, vo.getOrganId());
        assertEquals("租户 A", vo.getOrganName());
        assertEquals(OrganType.TENANT, vo.getOrganType());
        assertTrue(vo.isAdminCompany());
        assertEquals("/销售/华东", vo.getDeptPath());
        assertEquals(APP_ID, vo.getApplicationId());
        assertEquals(APP_ORGAN_ID, vo.getApplicationOrganId());
        verify(applicationEntryExaminer).check(eq(USER_ID), any(OrganVo.class), any(ApplicationVo.class));
    }

    @Test
    void resolvePrincipal_userMissing_shouldReject() {
        stubApplication();
        when(userService.selectByIdWithoutIsolation(USER_ID)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.resolvePrincipal(ORGAN_ID, USER_ID, APP_ID));
        assertEquals(BasisErrorCode.USER_NOT_EXISTS_ILLEGAL.code(), ex.getErrorCode());
    }

    @Test
    void resolvePrincipal_organMismatch_shouldReject() {
        stubApplication();
        stubUser(99L);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.resolvePrincipal(ORGAN_ID, USER_ID, APP_ID));
        assertEquals(BasisErrorCode.USER_NOT_EXISTS_ILLEGAL.code(), ex.getErrorCode());
    }

    @Test
    void resolvePrincipal_passportFrozen_shouldReject() {
        stubApplication();
        stubUser(ORGAN_ID);
        stubPassport(PassportStatus.FROZEN);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.resolvePrincipal(ORGAN_ID, USER_ID, APP_ID));
        assertEquals(BasisErrorCode.ACCOUNT_FROZEN.code(), ex.getErrorCode());
    }

    @Test
    void resolvePrincipal_organUnavailable_shouldReject() {
        stubApplication();
        stubUser(ORGAN_ID);
        stubPassport(PassportStatus.NORMAL);
        stubOrgan(OrganStatus.ACTIVE);
        doThrow(new BusinessException(BasisErrorCode.ORGAN_UNAVAILABLE))
            .when(applicationEntryExaminer).check(eq(USER_ID), any(OrganVo.class), any(ApplicationVo.class));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.resolvePrincipal(ORGAN_ID, USER_ID, APP_ID));
        assertEquals(BasisErrorCode.ORGAN_UNAVAILABLE.code(), ex.getErrorCode());
    }

    @Test
    void resolvePrincipal_applicationUnauthorized_shouldReject() {
        stubApplication();
        stubUser(ORGAN_ID);
        stubPassport(PassportStatus.NORMAL);
        stubOrgan(OrganStatus.ACTIVE);
        doThrow(new BusinessException(BasisErrorCode.APPLICATION_AUTHORIZATION_MISSING, APP_CODE))
            .when(applicationEntryExaminer).check(eq(USER_ID), any(OrganVo.class), any(ApplicationVo.class));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.resolvePrincipal(ORGAN_ID, USER_ID, APP_ID));
        assertEquals(BasisErrorCode.APPLICATION_AUTHORIZATION_MISSING.code(), ex.getErrorCode());
    }


    @Test
    void resolvePrincipal_applicationMissing_shouldReject() {
        when(applicationService.selectOne(APP_ID)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.resolvePrincipal(ORGAN_ID, USER_ID, APP_ID));
        assertEquals(SystemErrorCode.UNAUTHORIZED.code(), ex.getErrorCode());
    }

    private void stubApplication() {
        ApplicationVo application = new ApplicationVo();
        application.setId(APP_ID);
        application.setOrganId(APP_ORGAN_ID);
        application.setApplicationCode(APP_CODE);
        when(applicationService.selectOne(APP_ID)).thenReturn(application);
    }

    private void stubUser(Long organId) {
        UserVo user = new UserVo();
        user.setId(USER_ID);
        user.setPassportId(PASSPORT_ID);
        user.setOrganId(organId);
        user.setRealName("张三");
        user.setAdmin(Boolean.TRUE);
        when(userService.selectByIdWithoutIsolation(USER_ID)).thenReturn(user);
    }

    private void stubPassport(PassportStatus status) {
        PassportPo passport = new PassportPo();
        passport.setId(PASSPORT_ID);
        passport.setStatus(status.name());
        when(passportDao.selectByIdWithoutIsolation(PASSPORT_ID)).thenReturn(passport);
    }

    private void stubOrgan(OrganStatus status) {
        OrganVo organ = new OrganVo();
        organ.setId(ORGAN_ID);
        organ.setOrganName("租户 A");
        organ.setOrganType(OrganType.TENANT.name());
        organ.setStatus(status.name());
        organ.setAdmin(Boolean.TRUE);
        when(organService.selectList(any())).thenReturn(List.of(organ));
    }
}
