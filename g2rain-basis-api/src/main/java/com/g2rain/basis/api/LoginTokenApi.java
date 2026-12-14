package com.g2rain.basis.api;

import com.g2rain.basis.dto.LoginTokenDto;
import com.g2rain.basis.dto.LoginTokenSelectDto;
import com.g2rain.basis.vo.LoginTokenVo;
import com.g2rain.basis.vo.StaticAccessTokenResolveVo;
import com.g2rain.common.model.PageData;
import com.g2rain.common.model.PageSelectListDto;
import com.g2rain.common.model.Result;
import com.g2rain.common.web.TokenJWTPayload;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.PostExchange;

import java.util.List;


/**
 * 登录信息表, 记录了当前登录状态的相关信息API接口
 * 表名: login_token
 *
 * @author alpha
 * @since 2026/11/26
 */
@Tag(name = "登录令牌", description = "登录令牌相关接口")
public interface LoginTokenApi {

    /**
     * 根据条件查询列表
     *
     * @param selectDto 查询条件 DTO
     * @return 数据列表
     */
    @GetExchange("/list")
    @Operation(summary = "查询登录令牌列表", description = "根据查询条件返回登录令牌列表")
    Result<List<LoginTokenVo>> selectList(LoginTokenSelectDto selectDto);

    /**
     * 根据条件分页查询
     *
     * @param selectDto 查询条件DTO（包含分页参数）
     * @return 分页数据
     */
    @GetExchange("/page")
    @Operation(summary = "分页查询登录令牌列表", description = "分页查询登录令牌列表")
    Result<PageData<LoginTokenVo>> selectPage(PageSelectListDto<LoginTokenSelectDto> selectDto);

    @PostExchange("/{applicationCode}/save")
    @Operation(summary = "新增或更新登录令牌", hidden = true, description = "新增或更新登录状态令牌信息")
    Result<Long> save(@Parameter(description = "应用编码") @PathVariable String applicationCode, @RequestBody LoginTokenDto dto);

    /**
     * 获取指定用户在某应用下的登录令牌信息
     *
     * @param passportId      发码会话通行证 ID（可选；三方换票且带 userId 时由 IAM 传入）
     * @param userId          用户ID，可选；如果为空则默认获取当前登录用户的令牌信息
     * @param applicationCode 应用编码，用于区分不同应用的令牌上下文
     * @return 返回对应用户在指定应用下的 JWT 载荷信息
     */
    @GetExchange("/token_context")
    @Operation(summary = "获取登录令牌上下文", hidden = true, description = "获取指定用户在某应用下的登录令牌 JWT 载荷信息")
    Result<TokenJWTPayload> fetchTokenContext(
        @Parameter(description = "发码会话中的通行证 ID；为 true 且 userId 非空时必传，且须与用户所属 passport_id 一致，用于 passport_idp_binding 校验") @RequestParam(required = false) Long passportId,
        @Parameter(description = "用户标识") @RequestParam(required = false) Long userId,
        @Parameter(description = "应用编码") @RequestParam String applicationCode,
        @Parameter(description = "是否由外部身份源授权链路发码换票；为 true 且 userId 非空时校验 application_idp_provision 与 passport_idp_binding") @RequestParam(required = false) Boolean thirdPartyIdpLogin,
        @Parameter(description = "身份源类型，与 IdpType 枚举名一致") @RequestParam(required = false) String idpType,
        @Parameter(description = "IdP 稳定主体，如钉钉 unionId") @RequestParam(required = false) String idpSubject,
        @Parameter(description = "三方应用在 IdP 侧的应用标识，如钉钉 OAuth clientId") @RequestParam(required = false) String idpApplicationCode,
        @Parameter(description = "IdP 接入形态，与 IdpBindMode 及 passport_idp_binding.bind_mode 一致") @RequestParam(required = false) String bindMode
    );

    /**
     * 授权码换票：按接入码构建匿名会话（SessionType=ANONYMOUS）的登录令牌 JWT 载荷。
     *
     * @param entryKey        接入码
     * @param applicationCode 应用编码
     * @param thumbprint      DPoP 公钥指纹（RFC 7638，由 IAM 根据验签通过的公钥计算）
     * @return 匿名会话的 JWT 载荷信息
     */
    @GetExchange("/anonymous_token_context")
    @Operation(summary = "获取匿名登录令牌上下文", hidden = true, description = "按接入码构建匿名会话 JWT 载荷信息")
    Result<TokenJWTPayload> fetchAnonymousTokenContext(
        @Parameter(description = "接入码") @RequestParam String entryKey,
        @Parameter(description = "应用编码") @RequestParam String applicationCode,
        @Parameter(description = "DPoP 公钥指纹") @RequestParam String thumbprint
    );

    /**
     * 刷新：按接入码 ID 复核并重建匿名会话的登录令牌 JWT 载荷。
     *
     * @param entryId         接入码 ID（取自旧 token）
     * @param applicationCode 应用编码
     * @param thumbprint      DPoP 公钥指纹（RFC 7638，由 IAM 根据验签通过的公钥计算）
     * @return 匿名会话的 JWT 载荷信息
     */
    @GetExchange("/anonymous_refresh_context")
    @Operation(summary = "刷新匿名登录令牌上下文", hidden = true, description = "按接入码 ID 复核并重建匿名会话 JWT 载荷信息")
    Result<TokenJWTPayload> fetchAnonymousRefreshContext(
        @Parameter(description = "接入码 ID") @RequestParam Long entryId,
        @Parameter(description = "应用编码") @RequestParam String applicationCode,
        @Parameter(description = "DPoP 公钥指纹") @RequestParam String thumbprint
    );

    /**
     * 按机构和 DPoP 公钥指纹查询已存在的访客 ID。
     *
     * @param organId 机构 ID
     * @param thumbprint DPoP 公钥指纹（RFC 7638，由 IAM 计算）
     * @return 访客 ID；不存在时 {@code data} 为空
     * @since 2026/11/26
     */
    @GetExchange("/visitor_id")
    @Operation(summary = "查询访客 ID", hidden = true, description = "只查不建，供 IAM 签发员工令牌使用")
    Result<Long> findVisitorId(
        @Parameter(description = "机构 ID") @RequestParam Long organId,
        @Parameter(description = "DPoP 公钥指纹") @RequestParam String thumbprint
    );

    /**
     * 获取会员会话（SessionType=MEMBER）的登录令牌 JWT 载荷骨架。
     *
     * @param organId         可信租户机构 ID
     * @param applicationCode 入口应用编码
     * @return MEMBER 会话 JWT 载荷（不含 memberId）
     */
    @GetExchange("/member_token_context")
    @Operation(summary = "获取会员登录令牌上下文", hidden = true, description = "根据机构与应用构建 MEMBER 会话 JWT 载荷骨架")
    Result<TokenJWTPayload> fetchMemberTokenContext(
        @Parameter(description = "机构 ID") @RequestParam Long organId,
        @Parameter(description = "应用编码") @RequestParam String applicationCode
    );

    /**
     * 根据个人静态访问令牌（原始 API Key）解析状态与会话上下文。
     *
     * <p>
     * 网关 {@code ApiKeyFilter} 调用此接口：服务端对 apiKey 做 SHA-256 后查库，不向调用方返回哈希算法细节。
     * </p>
     *
     * @param apiKey Bearer 后的明文 Key（{@code sk-...}，长度 64）
     * @return {@code data==null} 表示不存在；非空见 {@link StaticAccessTokenResolveVo}
     */
    @GetExchange("/static_access_token_context")
    @Operation(summary = "解析个人静态访问令牌", hidden = true, description = "根据原始 API Key 解析令牌状态与会话上下文")
    Result<StaticAccessTokenResolveVo> fetchStaticTokenContext(@Parameter(description = "原始 API Key") @RequestParam String apiKey);
}
