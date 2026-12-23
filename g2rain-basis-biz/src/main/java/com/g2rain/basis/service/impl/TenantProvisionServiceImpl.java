package com.g2rain.basis.service.impl;



import lombok.extern.slf4j.Slf4j;
import com.g2rain.basis.client.TenantProvisionClient;
import com.g2rain.basis.client.dto.VerifyCreateOrganRequest;
import com.g2rain.basis.dao.OrganDao;
import com.g2rain.basis.dao.PassportIdpBindingDao;
import com.g2rain.basis.dao.RoleDao;
import com.g2rain.basis.dao.UserDao;
import com.g2rain.basis.dao.po.OrganPo;
import com.g2rain.basis.dao.po.PassportIdpBindingPo;
import com.g2rain.basis.dao.po.RolePo;
import com.g2rain.basis.dao.po.UserPo;
import com.g2rain.basis.dto.OrganDto;
import com.g2rain.basis.dto.OrganInviteRedisDto;
import com.g2rain.basis.dto.PassportIdpBindingSelectDto;
import com.g2rain.basis.dto.RoleSelectDto;
import com.g2rain.basis.dto.PassportJoinOrganDto;
import com.g2rain.basis.dto.TenantProvisionDto;
import com.g2rain.basis.dto.UserDto;
import com.g2rain.basis.dto.UserRoleRelationDto;
import com.g2rain.basis.dto.UserSelectDto;
import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.basis.enums.OrganStatus;
import com.g2rain.basis.enums.RoleType;
import com.g2rain.basis.service.IdpEnterpriseOrganService;
import com.g2rain.basis.service.OrganInviteRedisService;
import com.g2rain.basis.service.OrganProvisionService;
import com.g2rain.basis.service.RoleService;
import com.g2rain.basis.service.TenantProvisionService;
import com.g2rain.basis.service.UserRoleRelationService;
import com.g2rain.basis.service.UserService;
import com.g2rain.basis.vo.RoleVo;
import com.g2rain.basis.vo.UserVo;
import com.g2rain.common.enums.OrganType;
import com.g2rain.common.exception.BusinessException;
import com.g2rain.common.exception.ExceptionConverter;
import com.g2rain.common.exception.SystemErrorCode;
import com.g2rain.common.model.Result;
import com.g2rain.common.utils.Asserts;
import com.g2rain.common.utils.Collections;
import com.g2rain.common.utils.Strings;
import com.g2rain.common.web.PrincipalContextHolder;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 租户账号开通服务实现类
 *
 * <p>该实现类负责在指定租户下完成账号开通的最小可用能力，主要流程包括：
 * <ul>
 *     <li>创建机构及默认管理员角色</li>
 *     <li>为机构开通基础功能权限</li>
 *     <li>创建用户并关联账号</li>
 *     <li>为机构第一个用户分配默认管理员角色</li>
 * </ul>
 *
 * <p>注意事项：
 * <ul>
 *     <li>事务由 {@link org.springframework.transaction.annotation.Transactional} 保证，隔离级别为 READ_COMMITTED</li>
 *     <li>方法内部调用同类事务方法时，事务传播默认参与调用方事务</li>
 *     <li>保证幂等性：若机构已有用户，则不会重复分配管理员角色</li>
 * </ul>
 *
 * @author alpha
 * @since 2026/1/30
 */
@Service(value = "tenantProvisionServiceImpl")
@Slf4j
public class TenantProvisionServiceImpl implements TenantProvisionService {
    @Resource(name = "organProvisionServiceImpl")
    private OrganProvisionService organProvisionService;

    @Resource(name = "userServiceImpl")
    private UserService userService;

    @Resource(name = "roleServiceImpl")
    private RoleService roleService;

    @Resource(name = "userRoleRelationServiceImpl")
    private UserRoleRelationService userRoleRelationService;

    @Resource(name = "organDao")
    private OrganDao organDao;

    @Resource(name = "roleDao")
    private RoleDao roleDao;

    @Resource(name = "userDao")
    private UserDao userDao;

    @Resource
    private OrganInviteRedisService organInviteRedisService;

    @Resource(name = "passportIdpBindingDao")
    private PassportIdpBindingDao passportIdpBindingDao;

    @Resource(name = "idpEnterpriseOrganServiceImpl")
    private IdpEnterpriseOrganService idpEnterpriseOrganService;

    @Resource
    private TenantProvisionClient tenantProvisionClient;

    /**
     * 为账号在租户下开通最小可用功能。
     *
     * <p>主要流程：
     * <ol>
     *     <li>创建机构（含默认管理员角色）并开通基础功能</li>
     *     <li>创建用户</li>
     *     <li>判断机构是否已有用户，若无则为第一个用户分配默认管理员角色</li>
     *     <li>用户与默认管理员角色关联</li>
     * </ol>
     *
     * <p>事务保证：方法在单一事务中执行，抛异常则整个事务回滚。
     *
     * @param dto 租户开通账号所需信息
     * @return 成功标记 1:成功; 0:失败
     */
    @Override
    @SuppressWarnings("java:S6809")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public UserVo provisionAccount(TenantProvisionDto dto) {
        // 0. 参数校验
        OrganType.fromName(dto.getOrganType());
        Asserts.isTrue(Strings.isNotBlank(dto.getOrganName()),
            SystemErrorCode.PARAM_VAL_INVALID, "organName"
        );

        Long passportId = PrincipalContextHolder.getPassportId();
        Asserts.isTrue(passportId != null && passportId > 0, SystemErrorCode.UNAUTHORIZED);
        if (hasIdpBinding(passportId)) {
            verifyCreateOrganViaIam(passportId);
        }

        // 1. 创建机构、机构角色、开通功能
        OrganDto organDto = new OrganDto();
        organDto.setOrganName(dto.getOrganName());
        organDto.setOrganType(dto.getOrganType());
        Long organId = organProvisionService.createOrganWithoutIsolation(organDto);
        provisionEnterpriseOrganIfPresent(organId);

        // 2. 新增用户
        UserDto userDto = new UserDto();
        userDto.setOrganId(organId);
        userDto.setEmail(dto.getEmail());
        userDto.setMobile(dto.getMobile());
        userDto.setRealName(Objects.toString(dto.getRealName(),
            PrincipalContextHolder.getName()
        ));
        userDto.setPassportId(PrincipalContextHolder.getPassportId());
        long userId = userService.saveWithoutIsolation(userDto);

        // 新增的时候, 需要知道当前是否存在用户, 机构第一个用户通常都是管理员, 这个地方需要用分布式锁锁住可以, 不然并发会导致出现多个管理员
        if (userService.checkUserExists(organId) > 1) {
            return userService.selectByIdWithoutIsolation(userId);
        }

        // 通过机构查找默认角色
        RoleSelectDto roleSelect = new RoleSelectDto();
        roleSelect.setOrganId(organId);
        roleSelect.setRoleType(RoleType.ADMIN.name());
        List<RoleVo> roles = roleService.selectListWithoutIsolation(roleSelect);
        Asserts.isTrue(Collections.isNotEmpty(roles),
            BasisErrorCode.ADMIN_ROLE_NOT_EXISTS_ILLEGAL
        );

        // 3. 关联超管角色
        UserRoleRelationDto userRole = new UserRoleRelationDto();
        userRole.setUserId(userId);
        userRole.setRoleId(roles.getFirst().getId());
        userRoleRelationService.save(userRole);

        // 返回 user 信息给调用者
        return userService.selectByIdWithoutIsolation(userId);
    }

    /**
     * 三方登录 passport 开通租户时，按 {@code passport_idp_binding} 自动建立外部企业与 organ 的关联。
     */
    private void provisionEnterpriseOrganIfPresent(Long organId) {
        Long passportId = PrincipalContextHolder.getPassportId();
        if (passportId == null || passportId <= 0) {
            return;
        }
        PassportIdpBindingSelectDto query = new PassportIdpBindingSelectDto();
        query.setPassportId(passportId);
        List<PassportIdpBindingPo> bindings = passportIdpBindingDao.selectList(query);
        for (PassportIdpBindingPo binding : bindings) {
            String idpType = binding.getIdpType();
            String corpId = binding.getCorpId();
            if (Strings.isBlank(idpType) || Strings.isBlank(corpId)) {
                continue;
            }
            idpEnterpriseOrganService.ensureEnterpriseOrganBound(
                organId, idpType.trim(), corpId.trim(), null, true);
        }
    }

    private boolean hasIdpBinding(Long passportId) {
        PassportIdpBindingSelectDto query = new PassportIdpBindingSelectDto();
        query.setPassportId(passportId);
        return Collections.isNotEmpty(passportIdpBindingDao.selectList(query));
    }

    private void verifyCreateOrganViaIam(Long passportId) {
        Result<Void> result;
        try {
            result = tenantProvisionClient.verifyCreateOrgan(new VerifyCreateOrganRequest(passportId));
        } catch (Exception ex) {
            log.error("failed to verifyCreateOrganViaIam", ex);
            throw new BusinessException(BasisErrorCode.TENANT_PROVISION_VERIFY_FAILED);
        }
        if (!result.isSuccess()) {
            throw ExceptionConverter.of(result);
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public UserVo joinOrganByInvite(PassportJoinOrganDto dto) {
        Asserts.isTrue(Strings.isNotBlank(dto.getInviteCode()),
            SystemErrorCode.PARAM_VAL_INVALID, "inviteCode"
        );

        Long passportId = PrincipalContextHolder.getPassportId();
        Asserts.isTrue(passportId != null && passportId > 0,
            SystemErrorCode.PARAM_VAL_INVALID, "passportId"
        );

        OrganInviteRedisDto invite = organInviteRedisService.peekInvite(dto.getInviteCode());
        if (invite == null || invite.getOrganId() == null) {
            throw new BusinessException(BasisErrorCode.ORGAN_INVITE_INVALID);
        }

        Long organId = invite.getOrganId();
        UserSelectDto existingQuery = new UserSelectDto();
        existingQuery.setPassportId(passportId);
        existingQuery.setOrganId(organId);
        List<UserPo> existingUsers = userDao.selectListWithoutIsolation(existingQuery);
        if (!existingUsers.isEmpty()) {
            return userService.selectByIdWithoutIsolation(existingUsers.getFirst().getId());
        }

        OrganPo organ = organDao.selectById(organId);
        Asserts.isTrue(organ != null, BasisErrorCode.ORGAN_INVITE_TARGET_UNAVAILABLE);
        Asserts.isTrue(OrganStatus.ACTIVE.name().equals(organ.getStatus()),
            BasisErrorCode.ORGAN_INVITE_TARGET_UNAVAILABLE
        );

        Long roleId = invite.getRoleId();
        Asserts.isTrue(roleId != null && roleId > 0, BasisErrorCode.ORGAN_INVITE_ROLE_INVALID);
        RoleSelectDto roleSelect = new RoleSelectDto();
        roleSelect.setId(roleId);
        roleSelect.setOrganId(organId);
        List<RolePo> roles = roleDao.selectListWithoutIsolation(roleSelect);
        Asserts.isTrue(Collections.isNotEmpty(roles), BasisErrorCode.ORGAN_INVITE_ROLE_INVALID);
        RolePo role = roles.getFirst();
        Asserts.isTrue(Objects.equals(role.getOrganId(), organId),
            BasisErrorCode.ORGAN_INVITE_ROLE_INVALID
        );

        organInviteRedisService.consumeInvite(dto.getInviteCode());

        UserDto userDto = new UserDto();
        userDto.setOrganId(organId);
        userDto.setPassportId(passportId);
        userDto.setRealName(Objects.toString(
            PrincipalContextHolder.getName(),
            ""
        ));
        long userId = userService.saveWithoutIsolation(userDto);

        UserRoleRelationDto userRole = new UserRoleRelationDto();
        userRole.setUserId(userId);
        userRole.setRoleId(roleId);
        userRoleRelationService.save(userRole);

        return userService.selectByIdWithoutIsolation(userId);
    }
}
