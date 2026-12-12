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
     * 复核所用应用的标识
     */
    @Schema(description = "复核所用应用的标识")
    private Long applicationId;

    /**
     * 复核所用应用的所属机构标识
     */
    @Schema(description = "复核所用应用的所属机构标识")
    private Long applicationOrganId;
}
