package com.g2rain.basis.client;

import com.g2rain.basis.api.IdpSyncApi;
import org.springframework.web.service.annotation.HttpExchange;

/**
 * IAM IdP 通讯录同步 HTTP Service 客户端。
 */
@HttpExchange("/internal/idp_sync")
public interface IdpSyncClient extends IdpSyncApi {
}
