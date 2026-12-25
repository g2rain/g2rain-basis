package com.g2rain.basis.vo;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 企业应用授权凭证（仅服务间内部接口返回密文）。
 *
 * @author alpha
 * @since 2026/12/24
 */
@Getter
@Setter
@NoArgsConstructor
public class IdpEnterpriseApplicationAuthorizationCredentialVo {

    /**
     * 永久授权凭证密文。
     */
    private String credentialCiphertext;

    /**
     * 加密密钥编号。
     */
    private String credentialKeyId;
}
