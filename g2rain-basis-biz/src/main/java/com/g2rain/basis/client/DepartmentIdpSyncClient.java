package com.g2rain.basis.client;

import com.g2rain.department.api.DepartmentIdpSyncApi;
import org.springframework.web.service.annotation.HttpExchange;

/**
 * Department IdP 同步 HTTP Service 客户端。
 */
@HttpExchange("/department_idp_sync")
public interface DepartmentIdpSyncClient extends DepartmentIdpSyncApi {
}
