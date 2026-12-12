package com.g2rain.basis.vo;

import com.g2rain.common.web.BasePrincipal;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 受信身份查询返回的用户主体信息。
 * <p>
 * 字段即调用方组装 {@code PrincipalContext} 所需的全部身份字段，
 * 不含令牌时效、公钥、作用域列表。
 * </p>
 *
 * @author alpha
 * @since 2026/12/12
 */
@Setter
@Getter
@NoArgsConstructor
@Schema(description = "用户受信身份 VO")
public class UserPrincipalVo extends BasePrincipal {

    /**
     * 请求来源应用标识
     */
    @Schema(description = "请求来源应用标识")
    private Long applicationId;

    /**
     * 请求来源应用所属机构标识
     */
    @Schema(description = "请求来源应用所属机构标识")
    private Long applicationOrganId;
}
