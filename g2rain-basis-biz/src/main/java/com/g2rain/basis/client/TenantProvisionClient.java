package com.g2rain.basis.client;

import com.g2rain.basis.client.dto.VerifyCreateOrganRequest;
import com.g2rain.common.model.Result;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

/**
 * IAM 租户开通权限校验 HTTP Service 客户端。
 */
@HttpExchange("/internal/tenant_provision")
public interface TenantProvisionClient {

    @PostExchange("/verify_create_organ")
    Result<Void> verifyCreateOrgan(@RequestBody VerifyCreateOrganRequest request);
}
