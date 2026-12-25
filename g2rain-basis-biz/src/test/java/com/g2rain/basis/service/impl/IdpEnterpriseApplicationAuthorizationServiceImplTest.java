package com.g2rain.basis.service.impl;

import com.g2rain.basis.dao.IdpEnterpriseApplicationAuthorizationDao;
import com.g2rain.basis.dao.po.IdpEnterpriseApplicationAuthorizationPo;
import com.g2rain.basis.dto.IdpEnterpriseApplicationAuthorizationDto;
import com.g2rain.basis.dto.IdpEnterpriseApplicationAuthorizationResolveRequest;
import com.g2rain.basis.dto.IdpEnterpriseApplicationAuthorizationRevokeDto;
import com.g2rain.basis.dto.IdpEnterpriseApplicationAuthorizationSelectDto;
import com.g2rain.basis.dto.IdpEnterpriseApplicationAuthorizationUpsertDto;
import com.g2rain.basis.vo.IdpEnterpriseApplicationAuthorizationCredentialVo;
import com.g2rain.basis.vo.IdpEnterpriseApplicationAuthorizationResolveVo;
import com.g2rain.basis.vo.IdpEnterpriseApplicationAuthorizationVo;
import com.g2rain.common.exception.BusinessException;
import com.g2rain.common.id.IdGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IdpEnterpriseApplicationAuthorizationServiceImplTest {

    @Test
    void activeAuthorizationRequiresAgentId() {
        IdpEnterpriseApplicationAuthorizationDao dao =
            mock(IdpEnterpriseApplicationAuthorizationDao.class);
        when(dao.selectList(any())).thenReturn(List.of());
        IdpEnterpriseApplicationAuthorizationServiceImpl service =
            serviceWith(dao);
        IdpEnterpriseApplicationAuthorizationUpsertDto dto = upsert("ACTIVE");

        assertThrows(BusinessException.class, () -> service.upsert(dto));
    }

    @Test
    void pendingAuthorizationAllowsMissingAgentId() {
        IdpEnterpriseApplicationAuthorizationDao dao =
            mock(IdpEnterpriseApplicationAuthorizationDao.class);
        when(dao.selectList(any())).thenReturn(List.of());
        IdpEnterpriseApplicationAuthorizationServiceImpl service =
            serviceWith(dao);
        IdGenerator idGenerator = mock(IdGenerator.class);
        when(idGenerator.generateId()).thenReturn(100L);
        when(dao.insert(any())).thenReturn(1);
        service.setIdGenerator(idGenerator);

        assertEquals(100L, service.upsert(upsert("PENDING")));
    }

    @Test
    void revokeClearsCredentialsAndRetainsAgentId() {
        IdpEnterpriseApplicationAuthorizationDao dao =
            mock(IdpEnterpriseApplicationAuthorizationDao.class);
        IdpEnterpriseApplicationAuthorizationPo entity =
            new IdpEnterpriseApplicationAuthorizationPo();
        entity.setId(1L);
        entity.setVersion(0);
        entity.setIdpType("WECHAT_WORK");
        entity.setBindMode("THIRD_PARTY");
        entity.setIdpApplicationCode("suite");
        entity.setEnterpriseId("corp");
        entity.setInstalledApplicationId("agent");
        entity.setAuthorizationStatus("ACTIVE");
        entity.setCredentialCiphertext("cipher");
        entity.setCredentialKeyId("key");
        when(dao.selectList(any())).thenReturn(List.of(entity));
        when(dao.updateByVersion(any())).thenAnswer(invocation -> {
            IdpEnterpriseApplicationAuthorizationPo updated =
                invocation.getArgument(0);
            assertEquals("REVOKED", updated.getAuthorizationStatus());
            assertEquals("agent", updated.getInstalledApplicationId());
            assertNull(updated.getCredentialCiphertext());
            assertNull(updated.getCredentialKeyId());
            return 1;
        });
        IdpEnterpriseApplicationAuthorizationServiceImpl service =
            serviceWith(dao);
        IdpEnterpriseApplicationAuthorizationRevokeDto dto =
            new IdpEnterpriseApplicationAuthorizationRevokeDto();
        dto.setIdpType("WECHAT_WORK");
        dto.setIdpApplicationCode("suite");
        dto.setEnterpriseId("corp");

        assertEquals(1, service.revoke(dto));
    }

    @Test
    void managementListRedactsCredentialFields() {
        IdpEnterpriseApplicationAuthorizationDao dao =
            mock(IdpEnterpriseApplicationAuthorizationDao.class);
        IdpEnterpriseApplicationAuthorizationPo entity =
            new IdpEnterpriseApplicationAuthorizationPo();
        entity.setId(1L);
        entity.setIdpType("WECHAT_WORK");
        entity.setCredentialCiphertext("cipher");
        entity.setCredentialKeyId("key");
        entity.setRawAuthorization("{\"secret\":true}");
        when(dao.selectList(any())).thenReturn(List.of(entity));
        IdpEnterpriseApplicationAuthorizationServiceImpl service =
            serviceWith(dao);

        List<IdpEnterpriseApplicationAuthorizationVo> result =
            service.selectList(new IdpEnterpriseApplicationAuthorizationSelectDto());

        assertEquals(1, result.size());
        assertNull(result.getFirst().getCredentialCiphertext());
        assertNull(result.getFirst().getCredentialKeyId());
        assertNull(result.getFirst().getRawAuthorization());
    }

    @Test
    void managementSaveRejectsCredentialWrite() {
        IdpEnterpriseApplicationAuthorizationServiceImpl service =
            serviceWith(mock(IdpEnterpriseApplicationAuthorizationDao.class));
        IdpEnterpriseApplicationAuthorizationDto dto =
            new IdpEnterpriseApplicationAuthorizationDto();
        dto.setIdpType("WECHAT_WORK");
        dto.setCredentialCiphertext("cipher");

        assertThrows(BusinessException.class, () -> service.save(dto));
    }

    @Test
    void credentialReturnsCiphertextWhenActive() {
        IdpEnterpriseApplicationAuthorizationDao dao =
            mock(IdpEnterpriseApplicationAuthorizationDao.class);
        when(dao.selectList(any())).thenReturn(List.of(activeEntity()));
        IdpEnterpriseApplicationAuthorizationServiceImpl service = serviceWith(dao);

        IdpEnterpriseApplicationAuthorizationCredentialVo result =
            service.credential(resolveRequest("THIRD_PARTY"));

        assertNotNull(result);
        assertEquals("cipher", result.getCredentialCiphertext());
        assertEquals("key-1", result.getCredentialKeyId());
    }

    @Test
    void credentialReturnsEmptyWhenRevoked() {
        IdpEnterpriseApplicationAuthorizationPo entity = activeEntity();
        entity.setAuthorizationStatus("REVOKED");
        IdpEnterpriseApplicationAuthorizationDao dao =
            mock(IdpEnterpriseApplicationAuthorizationDao.class);
        when(dao.selectList(any())).thenReturn(List.of(entity));

        assertNull(serviceWith(dao).credential(resolveRequest("THIRD_PARTY")));
    }

    @Test
    void credentialReturnsEmptyWhenBindModeMismatch() {
        IdpEnterpriseApplicationAuthorizationDao dao =
            mock(IdpEnterpriseApplicationAuthorizationDao.class);
        when(dao.selectList(any())).thenReturn(List.of(activeEntity()));

        assertNull(serviceWith(dao).credential(resolveRequest("INTERNAL")));
    }

    @Test
    void resolveStillOmitsCiphertext() {
        IdpEnterpriseApplicationAuthorizationDao dao =
            mock(IdpEnterpriseApplicationAuthorizationDao.class);
        when(dao.selectList(any())).thenReturn(List.of(activeEntity()));

        IdpEnterpriseApplicationAuthorizationResolveVo result =
            serviceWith(dao).resolve(resolveRequest("THIRD_PARTY"));

        assertNotNull(result);
        assertEquals("ACTIVE", result.getAuthorizationStatus());
        assertEquals("corp", result.getEnterpriseId());
    }

    private static IdpEnterpriseApplicationAuthorizationPo activeEntity() {
        IdpEnterpriseApplicationAuthorizationPo entity =
            new IdpEnterpriseApplicationAuthorizationPo();
        entity.setId(1L);
        entity.setIdpType("WECHAT_WORK");
        entity.setBindMode("THIRD_PARTY");
        entity.setIdpApplicationCode("suite");
        entity.setEnterpriseId("corp");
        entity.setInstalledApplicationId("agent");
        entity.setAuthorizationStatus("ACTIVE");
        entity.setCredentialCiphertext("cipher");
        entity.setCredentialKeyId("key-1");
        return entity;
    }

    private static IdpEnterpriseApplicationAuthorizationResolveRequest resolveRequest(
        String bindMode) {
        IdpEnterpriseApplicationAuthorizationResolveRequest request =
            new IdpEnterpriseApplicationAuthorizationResolveRequest();
        request.setIdpType("WECHAT_WORK");
        request.setBindMode(bindMode);
        request.setIdpApplicationCode("suite");
        request.setEnterpriseId("corp");
        return request;
    }

    private static IdpEnterpriseApplicationAuthorizationServiceImpl serviceWith(
        IdpEnterpriseApplicationAuthorizationDao dao) {
        IdpEnterpriseApplicationAuthorizationServiceImpl service =
            new IdpEnterpriseApplicationAuthorizationServiceImpl();
        ReflectionTestUtils.setField(service, "dao", dao);
        return service;
    }

    private static IdpEnterpriseApplicationAuthorizationUpsertDto upsert(
        String status) {
        IdpEnterpriseApplicationAuthorizationUpsertDto dto =
            new IdpEnterpriseApplicationAuthorizationUpsertDto();
        dto.setIdpType("WECHAT_WORK");
        dto.setBindMode("THIRD_PARTY");
        dto.setIdpApplicationCode("suite");
        dto.setEnterpriseId("corp");
        dto.setAuthorizationStatus(status);
        return dto;
    }
}
