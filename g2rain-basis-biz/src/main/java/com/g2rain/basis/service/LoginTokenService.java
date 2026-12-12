package com.g2rain.basis.service;

import com.g2rain.basis.dto.LoginTokenDto;
import com.g2rain.basis.dto.LoginTokenSelectDto;
import com.g2rain.basis.vo.LoginTokenVo;
import com.g2rain.basis.vo.StaticAccessTokenResolveVo;
import com.g2rain.basis.vo.UserPrincipalVo;
import com.g2rain.common.exception.BusinessException;
import com.g2rain.common.model.PageData;
import com.g2rain.common.model.PageSelectListDto;
import com.g2rain.common.web.ApplicationScope;
import com.g2rain.common.web.TokenJWTPayload;

import java.util.List;

/**
 * 登录信息表, 记录了当前登录状态的相关信息服务接口
 * 表名: login_token
 *
 * @author Alpha
 */
public interface LoginTokenService {

    /**
     * 根据条件查询列表
     *
     * @param selectDto 查询条件 DTO
     * @return VO 对象列表
     */
    List<LoginTokenVo> selectList(LoginTokenSelectDto selectDto);

    /**
     * 根据条件分页查询
     *
     * @param selectDto 查询条件DTO（包含分页参数）
     * @return 分页 V O数据
     */
    PageData<LoginTokenVo> selectPage(PageSelectListDto<LoginTokenSelectDto> selectDto);

    /**
     * 新增或更新数据
     *
     * @param applicationCode 应用编码
     * @param dto             数据传输对象
     * @return 操作结果（影响行数）
     */
    Long save(String applicationCode, LoginTokenDto dto);

    /**
     * 根据 ID 删除数据
     *
     * @param id 主键 ID
     * @return 操作结果（影响行数）
     */
    int delete(Long id);

    /**
     * 构建 Token JWT 的载荷信息。
     *
     * <p>根据用户 ID 和应用编码一次性查询用户信息、机构信息、应用信息及应用作用域，
     * 并封装到 {@link TokenJWTPayload} 中，用于生成登录后的 Token。</p>
     *
     * <p>逻辑说明：</p>
     * <ol>
     *     <li>如果 userId 为 null，则返回默认 Passport 类型的 Token 载荷。</li>
     *     <li>查询用户信息，并设置用户相关字段（ID、姓名、管理员标识）。</li>
     *     <li>查询机构信息，并校验机构状态是否激活，同时设置机构相关字段（ID、名称、类型、是否管理员公司）。</li>
     *     <li>查询应用信息及应用作用域，并封装到 {@link ApplicationScope} 列表中。</li>
     * </ol>
     *
     * @param passportId           发码侧会话中的通行证 ID；三方发码换票且 {@code userId} 非空时必传，且须与用户 {@code passport_id} 一致
     * @param userId               用户 ID，可为 null（表示 Passport 会话）
     * @param applicationCode      应用编码
     * @param thirdPartyIdpLogin   是否外部身份源授权链路发码；为 {@link Boolean#TRUE} 且 {@code userId} 非空时校验
     *                               {@code application_idp_provision} 与 {@code passport_idp_binding}
     * @param idpType              身份源类型（与授权码中快照一致）
     * @param idpSubject           IdP 稳定主体
     * @param idpApplicationCode   三方应用在 IdP 侧的标识（如钉钉 OAuth clientId）
     * @param bindMode             IdP 接入形态，与 {@code passport_idp_binding.bind_mode} 一致
     * @return 构建完成的 {@link TokenJWTPayload}，包含用户、机构、应用及应用作用域信息
     * @throws BusinessException 当用户、机构或应用不存在，或机构不可用时抛出
     */
    TokenJWTPayload fetchTokenContext(Long passportId, Long userId, String applicationCode, Boolean thirdPartyIdpLogin,
                                      String idpType, String idpSubject, String idpApplicationCode, String bindMode);

    /**
     * 授权码换票：按接入码构建匿名会话的 Token JWT 载荷信息。
     *
     * @param entryKey        接入码
     * @param applicationCode 应用编码
     * @param thumbprint      DPoP 公钥指纹（RFC 7638，由 IAM 计算）
     * @return 匿名会话的 {@link TokenJWTPayload}
     * @throws BusinessException 接入码不可用、机构不可用或应用未开通时抛出
     */
    TokenJWTPayload fetchAnonymousTokenContext(String entryKey, String applicationCode, String thumbprint);

    /**
     * 刷新：按接入码 ID 复核并重建匿名会话的 Token JWT 载荷信息。
     *
     * @param entryId         接入码 ID（取自旧 token）
     * @param applicationCode 应用编码
     * @param thumbprint      DPoP 公钥指纹（RFC 7638，由 IAM 计算）
     * @return 匿名会话的 {@link TokenJWTPayload}
     * @throws BusinessException 接入码不可用、机构不可用或应用未开通时抛出
     */
    TokenJWTPayload fetchAnonymousRefreshContext(Long entryId, String applicationCode, String thumbprint);

    /**
     * 构建会员会话（SessionType=MEMBER）的 Token JWT 载荷骨架。
     *
     * <p>含机构、入口应用 scopes 与时间窗；不含 {@code memberId}（由 IAM 在 resolve 后填入）。
     * 机构必须为租户类型且可用。</p>
     *
     * @param organId         可信租户机构 ID
     * @param applicationCode 入口应用编码（与 Client DPoP acd 一致）
     * @return MEMBER 会话 JWT 载荷骨架
     */
    TokenJWTPayload fetchMemberTokenContext(Long organId, String applicationCode);

    /**
     * 根据个人静态访问令牌解析状态与会话上下文。
     *
     * @param apiKey 原始 API Key（明文）
     * @return {@code null} 表示不存在；吊销态仅含 status；激活态含 {@link com.g2rain.basis.vo.StaticAccessTokenContextVo}
     */
    StaticAccessTokenResolveVo fetchStaticTokenContext(String apiKey);

    /**
     * 按机构、用户与应用复核受信身份（只读，不缓存）。
     *
     * @param organId         身份锚点机构 ID
     * @param userId          身份锚点用户 ID
     * @param applicationCode 应用编码
     * @return 用户受信身份
     * @throws BusinessException 用户不存在、机构不符、通行证冻结、机构停用或应用未授权时抛出
     */
    UserPrincipalVo resolvePrincipal(Long organId, Long userId, String applicationCode);
}
