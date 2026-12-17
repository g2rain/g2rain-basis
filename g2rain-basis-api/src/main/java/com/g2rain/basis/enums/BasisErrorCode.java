package com.g2rain.basis.enums;


import com.g2rain.common.exception.ErrorCode;
import com.g2rain.common.exception.ErrorKind;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * @author alpha
 * @since 2025/12/5
 */
@Schema(description = "基础模块错误码枚举")
public enum BasisErrorCode implements ErrorCode {
    @Schema(description = "SELF_RELATION_ILLEGAL")
    SELF_RELATION_ILLEGAL("basis.40001", ErrorKind.INVALID_ARGUMENT, "自关联非法"),

    @Schema(description = "CIRCULAR_DEPENDENCY_ILLEGAL")
    CIRCULAR_DEPENDENCY_ILLEGAL("basis.40002", ErrorKind.INVALID_ARGUMENT, "循环依赖非法"),

    @Schema(description = "HIERARCHY_ATTACHMENT_ILLEGAL")
    HIERARCHY_ATTACHMENT_ILLEGAL("basis.40003", ErrorKind.INVALID_ARGUMENT, "层级挂载操作非法"),

    @Schema(description = "NON_DIRECT_DELETE_ILLEGAL")
    NON_DIRECT_DELETE_ILLEGAL("basis.40004", ErrorKind.INVALID_ARGUMENT, "非直属关系禁止删除"),

    @Schema(description = "NON_LEAF_DELETE_ILLEGAL")
    NON_LEAF_DELETE_ILLEGAL("basis.40005", ErrorKind.INVALID_ARGUMENT, "只能删除没有下级的组织节点"),

    @Schema(description = "KEY_PAIR_GENERATION_FAILED")
    KEY_PAIR_GENERATION_FAILED("basis.40006", ErrorKind.INVALID_ARGUMENT, "公私钥生成失败"),

    @Schema(description = "PASSWORD_ENCRYPTION_FAILED")
    PASSWORD_ENCRYPTION_FAILED("basis.40007", ErrorKind.INVALID_ARGUMENT, "密码加密失败"),

    @Schema(description = "PASSWORD_HASH_FORMAT_INVALID")
    PASSWORD_HASH_FORMAT_INVALID("basis.40008", ErrorKind.INVALID_ARGUMENT, "密码哈希格式无效"),

    @Schema(description = "PARAM_ALREADY_EXISTS")
    PARAM_ALREADY_EXISTS("basis.40009", ErrorKind.CONFLICT, "参数 {0:paramName} 的值 {1:paramValue} 已存在"),

    @Schema(description = "PUBLISHED_UPDATE_ILLEGAL")
    PUBLISHED_UPDATE_ILLEGAL("basis.40010", ErrorKind.INVALID_ARGUMENT, "已发布的应用数据不允许修改"),

    @Schema(description = "PUBLISHED_DELETE_ILLEGAL")
    PUBLISHED_DELETE_ILLEGAL("basis.40011", ErrorKind.INVALID_ARGUMENT, "已发布的应用数据不允许删除"),

    @Schema(description = "INTEGRATED_APP_CLASSIFY_ILLEGAL")
    INTEGRATED_APP_CLASSIFY_ILLEGAL("basis.40012", ErrorKind.INVALID_ARGUMENT, "调整具备集成功能，请先删除应用归类数据"),

    @Schema(description = "NON_SUB_APPLICATION_CLASSIFY_ILLEGAL")
    NON_SUB_APPLICATION_CLASSIFY_ILLEGAL("basis.40013", ErrorKind.INVALID_ARGUMENT, "非子应用不允许进行应用归类"),

    @Schema(description = "NON_MAIN_APPLICATION_CLASSIFY_ILLEGAL")
    NON_MAIN_APPLICATION_CLASSIFY_ILLEGAL("basis.40014", ErrorKind.INVALID_ARGUMENT, "非主应用不允许作为归类目标"),

    @Schema(description = "DEL_LANDING_CALLBACK_APPLICATION_ILLEGAL")
    DEL_LANDING_CALLBACK_APPLICATION_ILLEGAL("basis.40015", ErrorKind.INVALID_ARGUMENT, "不允许删除默认应用"),

    @Schema(description = "DELIVERY_SCOPE_RESTRICTED_ILLEGAL")
    DELIVERY_SCOPE_RESTRICTED_ILLEGAL("basis.40016", ErrorKind.INVALID_ARGUMENT, "交易开通类型不允许设置平台运营交付范围"),

    @Schema(description = "CONTROL_UNIT_CROSS_APP_NOT_ALLOWED")
    CONTROL_UNIT_CROSS_APP_NOT_ALLOWED("basis.40017", ErrorKind.INVALID_ARGUMENT, "不允许跨应用设置功能权限"),

    @Schema(description = "MENU_CROSS_APP_NOT_ALLOWED")
    MENU_CROSS_APP_NOT_ALLOWED("basis.40018", ErrorKind.INVALID_ARGUMENT, "不允许跨应用设置菜单"),

    @Schema(description = "MENU_SELF_RELATION_ILLEGAL")
    MENU_SELF_RELATION_ILLEGAL("basis.40019", ErrorKind.INVALID_ARGUMENT, "菜单不允许自关联"),

    @Schema(description = "DEL_ADMIN_ROLE_ILLEGAL")
    DEL_ADMIN_ROLE_ILLEGAL("basis.40020", ErrorKind.INVALID_ARGUMENT, "不允许删除超管角色"),

    @Schema(description = "DEL_ADMIN_ROLE_CONTROL_UNIT_ILLEGAL")
    DEL_ADMIN_ROLE_CONTROL_UNIT_ILLEGAL("basis.40021", ErrorKind.INVALID_ARGUMENT, "不允许删除超管角色的功能权限"),

    @Schema(description = "ADD_ADMIN_ROLE_CONTROL_UNIT_ILLEGAL")
    ADD_ADMIN_ROLE_CONTROL_UNIT_ILLEGAL("basis.40022", ErrorKind.INVALID_ARGUMENT, "不允许给超管角色添加功能权限"),

    @Schema(description = "CONTROL_UNIT_INVALID_FOR_ROLE")
    CONTROL_UNIT_INVALID_FOR_ROLE("basis.40023", ErrorKind.NOT_FOUND, "功能权限不存在或已关停，角色不允许设置该功能权限"),

    @Schema(description = "ADMIN_ROLE_NOT_EXISTS_ILLEGAL")
    ADMIN_ROLE_NOT_EXISTS_ILLEGAL("basis.40024", ErrorKind.FAILED_PRECONDITION, "机构不存在默认角色, 请为机构添加默认角色"),

    @Schema(description = "DEL_ACCOUNT_ILLEGAL")
    DEL_ACCOUNT_ILLEGAL("basis.40025", ErrorKind.INVALID_ARGUMENT, "存在用户关联，不能删除账号"),

    @Schema(description = "DEL_ROLE_ILLEGAL")
    DEL_ROLE_ILLEGAL("basis.40026", ErrorKind.INVALID_ARGUMENT, "存在用户关联，不能删除角色"),

    @Schema(description = "ACCOUNT_FROZEN")
    ACCOUNT_FROZEN("basis.40027", ErrorKind.INVALID_ARGUMENT, "账号已冻结"),

    @Schema(description = "USERNAME_OR_PASSWORD_INCORRECT")
    USERNAME_OR_PASSWORD_INCORRECT("basis.40028", ErrorKind.INVALID_ARGUMENT, "用户名或密码不正确"),

    @Schema(description = "ORGAN_UNAVAILABLE")
    ORGAN_UNAVAILABLE("basis.40029", ErrorKind.FAILED_PRECONDITION, "机构不可用，请确认机构状态"),

    @Schema(description = "APP_AUTHORIZATION_UNMODIFIABLE")
    APP_AUTHORIZATION_UNMODIFIABLE("basis.40030", ErrorKind.INVALID_ARGUMENT, "应用授权记录不可修改"),

    @Schema(description = "APP_AUTHORIZATION_UNDELETABLE")
    APP_AUTHORIZATION_UNDELETABLE("basis.40031", ErrorKind.INVALID_ARGUMENT, "应用授权记录不可删除"),

    @Schema(description = "DEL_ORGAN_UNDELETABLE")
    DEL_ORGAN_UNDELETABLE("basis.40032", ErrorKind.INVALID_ARGUMENT, "机构记录不可删除"),

    @Schema(description = "DEL_ADMIN_USER_UNDELETABLE")
    DEL_ADMIN_USER_UNDELETABLE("basis.40033", ErrorKind.INVALID_ARGUMENT, "管理员不可删除"),

    @Schema(description = "DEL_APP_EXIST_DOMAIN_UNDELETABLE")
    DEL_APP_EXIST_DOMAIN_UNDELETABLE("basis.40034", ErrorKind.INVALID_ARGUMENT, "存在业务能力, 不允许删除应用"),

    @Schema(description = "DEL_APP_EXIST_AUTH_UNDELETABLE")
    DEL_APP_EXIST_AUTH_UNDELETABLE("basis.40035", ErrorKind.INVALID_ARGUMENT, "存在授权记录, 不允许删除应用"),

    @Schema(description = "DEL_RESOURCE_EXIST_CONTROL_UNIT_UNDELETABLE")
    DEL_RESOURCE_EXIST_CONTROL_UNIT_UNDELETABLE("basis.40036", ErrorKind.INVALID_ARGUMENT, "已关联功能权限, 不允许删除资源"),

    @Schema(description = "DEL_RESOURCE_EXIST_ELEMENT_UNDELETABLE")
    DEL_RESOURCE_EXIST_ELEMENT_UNDELETABLE("basis.40037", ErrorKind.INVALID_ARGUMENT, "已关联页面元素, 不允许删除资源"),

    @Schema(description = "DEL_API_EXIST_RESOURCE_API_UNDELETABLE")
    DEL_API_EXIST_RESOURCE_API_UNDELETABLE("basis.40038", ErrorKind.INVALID_ARGUMENT, "已关联资源接口, 不允许删除后端接口"),

    @Schema(description = "RESOURCE_UPLOAD_FAIL")
    RESOURCE_UPLOAD_FAIL("basis.40039", ErrorKind.INVALID_ARGUMENT, "资源文件解析失败"),

    @Schema(description = "PUB_CONTROL_UNIT_LOCKED")
    PUB_CONTROL_UNIT_LOCKED("basis.40040", ErrorKind.INVALID_ARGUMENT, "已发布功能权限禁止操作"),

    @Schema(description = "PUB_CONTROL_UNIT_READONLY")
    PUB_CONTROL_UNIT_READONLY("basis.40041", ErrorKind.INVALID_ARGUMENT, "已发布功能权限不可修改状态"),

    @Schema(description = "DEL_MENU_EXIST_CHILD_MENU_UNDELETABLE")
    DEL_MENU_EXIST_CHILD_MENU_UNDELETABLE("basis.40042", ErrorKind.INVALID_ARGUMENT, "存在子菜单, 不允许删除菜单"),

    @Schema(description = "ADD_CONTROL_UNIT_READONLY_ILLEGAL")
    ADD_CONTROL_UNIT_READONLY_ILLEGAL("basis.40043", ErrorKind.INVALID_ARGUMENT, "不允许关联未发布的功能权限"),

    @Schema(description = "DEL_LANDING_CONTROL_UNIT_ILLEGAL")
    DEL_LANDING_CONTROL_UNIT_ILLEGAL("basis.40044", ErrorKind.INVALID_ARGUMENT, "不允许删除默认功能权限"),

    @Schema(description = "OPERATION_ORG_CREATE_DENIED")
    OPERATION_ORG_CREATE_DENIED("basis.40045", ErrorKind.INVALID_ARGUMENT, "运营公司不允许创建机构"),

    @Schema(description = "OLD_PASSWORD_ILLEGAL")
    OLD_PASSWORD_ILLEGAL("basis.40046", ErrorKind.INVALID_ARGUMENT, "旧密码不正确"),

    @Schema(description = "BUSINESS_CAPABILITY_DISABLED")
    BUSINESS_CAPABILITY_DISABLED("basis.40047", ErrorKind.INVALID_ARGUMENT, "业务能力已关停，请续费后再登录"),

    @Schema(description = "PUB_KEY_UNSUPPORTED_ALGORITHM")
    PUB_KEY_UNSUPPORTED_ALGORITHM("basis.40048", ErrorKind.INVALID_ARGUMENT, "不支持的公钥算法"),

    @Schema(description = "PUB_KEY_TYPE_MISMATCH")
    PUB_KEY_TYPE_MISMATCH("basis.40049", ErrorKind.INVALID_ARGUMENT, "公钥类型与算法不匹配"),

    @Schema(description = "PUB_KEY_INVALID_KEY")
    PUB_KEY_INVALID_KEY("basis.40050", ErrorKind.INVALID_ARGUMENT, "无效公钥"),

    @Schema(description = "USER_NOT_EXISTS_ILLEGAL")
    USER_NOT_EXISTS_ILLEGAL("basis.40051", ErrorKind.NOT_FOUND, "用户不存在"),

    @Schema(description = "RESOURCE_API_EXISTS_ILLEGAL")
    RESOURCE_API_EXISTS_ILLEGAL("basis.40052", ErrorKind.INVALID_ARGUMENT, "已关联资源接口, 不允许删除服务注册信息"),

    @Schema(description = "APPLICATION_IDP_PROVISION_MISSING")
    APPLICATION_IDP_PROVISION_MISSING("basis.40053", ErrorKind.INVALID_ARGUMENT, "当前外部身份源应用未与该平台应用建立绑定"),

    @Schema(description = "PASSPORT_IDP_BINDING_MISMATCH")
    PASSPORT_IDP_BINDING_MISMATCH("basis.40054", ErrorKind.INVALID_ARGUMENT, "当前通行证与此外部身份源主体或应用绑定不一致"),

    @Schema(description = "PASSWORD_NOT_TRUSTED")
    PASSWORD_NOT_TRUSTED("basis.40055", ErrorKind.INVALID_ARGUMENT, "账号尚未设置可信密码，请使用第三方登录或修改密码后再试"),

    @Schema(description = "ONLY_OWN_ORG_APIKEY_ALLOWED")
    ONLY_OWN_ORG_APIKEY_ALLOWED("basis.40056", ErrorKind.INVALID_ARGUMENT, "只能创建本机构的 API Key"),

    @Schema(description = "IDP_ENTERPRISE_ORGAN_NOT_BOUND")
    IDP_ENTERPRISE_ORGAN_NOT_BOUND("basis.40057", ErrorKind.INVALID_ARGUMENT, "当前租户尚未绑定该外部企业，请联系管理员完成三方企业绑定"),

    @Schema(description = "IDP_ENTERPRISE_ORGAN_NOT_FOUND")
    IDP_ENTERPRISE_ORGAN_NOT_FOUND("basis.40068", ErrorKind.NOT_FOUND, "未找到该外部企业与平台机构的有效映射"),

    @Schema(description = "IDP_ENTERPRISE_ORGAN_AMBIGUOUS")
    IDP_ENTERPRISE_ORGAN_AMBIGUOUS("basis.40069", ErrorKind.INVALID_ARGUMENT, "该外部企业存在多条有效机构映射，无法唯一确定租户"),

    @Schema(description = "PASSPORT_IDP_SUBJECT_ALREADY_BOUND")
    PASSPORT_IDP_SUBJECT_ALREADY_BOUND("basis.40058", ErrorKind.CONFLICT, "该外部身份源账号已绑定其他通行证，无法重复绑定"),

    @Schema(description = "IDP_ENTERPRISE_ALREADY_BOUND_TO_OTHER_ORGAN")
    IDP_ENTERPRISE_ALREADY_BOUND_TO_OTHER_ORGAN("basis.40063", ErrorKind.CONFLICT, "该外部企业已绑定其他机构，无法重复绑定"),

    @Schema(description = "IDP_ENTERPRISE_BINDING_INACTIVE_EXISTS")
    IDP_ENTERPRISE_BINDING_INACTIVE_EXISTS("basis.40064", ErrorKind.INVALID_ARGUMENT, "该外部企业存在已停用的绑定配置，请先删除后再添加"),

    @Schema(description = "ORGAN_INVITE_INVALID")
    ORGAN_INVITE_INVALID("basis.40059", ErrorKind.INVALID_ARGUMENT, "邀请码无效或已过期"),

    @Schema(description = "ORGAN_INVITE_TARGET_UNAVAILABLE")
    ORGAN_INVITE_TARGET_UNAVAILABLE("basis.40060", ErrorKind.FAILED_PRECONDITION, "目标机构不可用，无法加入"),

    @Schema(description = "ORGAN_INVITE_ROLE_INVALID")
    ORGAN_INVITE_ROLE_INVALID("basis.40061", ErrorKind.INVALID_ARGUMENT, "邀请码关联的角色无效，请重新生成邀请码"),

    @Schema(description = "ORGAN_INVITE_GENERATE_FORBIDDEN")
    ORGAN_INVITE_GENERATE_FORBIDDEN("basis.40062", ErrorKind.PERMISSION_DENIED, "无权为该机构生成邀请码"),

    @Schema(description = "TENANT_IDP_SYNC_NOT_BOUND")
    TENANT_IDP_SYNC_NOT_BOUND("basis.40065", ErrorKind.INVALID_ARGUMENT, "租户未绑定外部企业或 IdP 应用"),

    @Schema(description = "TENANT_IDP_SYNC_FORBIDDEN")
    TENANT_IDP_SYNC_FORBIDDEN("basis.40066", ErrorKind.PERMISSION_DENIED, "无权执行租户 IdP 同步"),

    @Schema(description = "TENANT_IDP_SYNC_IDP_TYPE_UNSUPPORTED")
    TENANT_IDP_SYNC_IDP_TYPE_UNSUPPORTED("basis.40067", ErrorKind.INVALID_ARGUMENT, "当前仅支持钉钉（DINGTALK）通讯录同步"),

    @Schema(description = "TENANT_IDP_SYNC_IDP_FETCH_FAILED")
    TENANT_IDP_SYNC_IDP_FETCH_FAILED("basis.50201", ErrorKind.UPSTREAM_FAILED, "拉取 IdP 通讯录失败"),

    @Schema(description = "TENANT_IDP_SYNC_DEPARTMENT_FAILED")
    TENANT_IDP_SYNC_DEPARTMENT_FAILED("basis.50202", ErrorKind.UPSTREAM_FAILED, "部门同步失败"),

    @Schema(description = "TENANT_IDP_SYNC_SNAPSHOT_INCOMPLETE")
    TENANT_IDP_SYNC_SNAPSHOT_INCOMPLETE("basis.50203", ErrorKind.FAILED_PRECONDITION, "IdP 通讯录快照不完整，已阻断 FULL 对账删除"),

    @Schema(description = "TENANT_IDP_SYNC_SNAPSHOT_EMPTY")
    TENANT_IDP_SYNC_SNAPSHOT_EMPTY("basis.50204", ErrorKind.FAILED_PRECONDITION, "IdP 通讯录快照为空且租户已有同步数据，已阻断 FULL 对账删除"),

    @Schema(description = "TENANT_IDP_SYNC_RECONCILE_RATIO_EXCEEDED")
    TENANT_IDP_SYNC_RECONCILE_RATIO_EXCEEDED("basis.50205", ErrorKind.FAILED_PRECONDITION, "FULL 对账删除比例超过安全阈值，已阻断同步"),

    @Schema(description = "IDP_ENTERPRISE_APPLICATION_AUTHORIZATION_NOT_ACTIVE")
    IDP_ENTERPRISE_APPLICATION_AUTHORIZATION_NOT_ACTIVE(
        "basis.40068", ErrorKind.INVALID_ARGUMENT, "外部企业应用尚未授权或授权已失效"),

    @Schema(description = "IDP_ENTERPRISE_APPLICATION_AGENT_MISSING")
    IDP_ENTERPRISE_APPLICATION_AGENT_MISSING(
        "basis.40069", ErrorKind.INVALID_ARGUMENT, "有效的外部企业应用授权必须包含安装应用标识"),

    @Schema(description = "LANDING_CONTROL_DOMAIN_TRADE_ILLEGAL")
    LANDING_CONTROL_DOMAIN_TRADE_ILLEGAL("basis.40070", ErrorKind.INVALID_ARGUMENT, "交易开通类型控制域不允许设为默认控制域"),

    @Schema(description = "LANDING_CONTROL_DOMAIN_SCOPE_ILLEGAL")
    LANDING_CONTROL_DOMAIN_SCOPE_ILLEGAL("basis.40071", ErrorKind.INVALID_ARGUMENT, "仅客户交付范围的控制域可设为默认控制域"),

    @Schema(description = "LANDING_CONTROL_DOMAIN_WITHOUT_UNITS")
    LANDING_CONTROL_DOMAIN_WITHOUT_UNITS("basis.40072", ErrorKind.INVALID_ARGUMENT, "默认控制域须至少关联一个控制单元"),

    @Schema(description = "DEL_LANDING_CONTROL_DOMAIN_ILLEGAL")
    DEL_LANDING_CONTROL_DOMAIN_ILLEGAL("basis.40073", ErrorKind.INVALID_ARGUMENT, "不允许删除默认控制域"),

    @Schema(description = "TENANT_PROVISION_VERIFY_FAILED")
    TENANT_PROVISION_VERIFY_FAILED("basis.40074", ErrorKind.INVALID_ARGUMENT, "租户开通权限校验失败，请稍后重试"),

    @Schema(description = "SESSION_TYPE_UPDATE_ILLEGAL")
    SESSION_TYPE_UPDATE_ILLEGAL("basis.40075", ErrorKind.INVALID_ARGUMENT, "控制单元会话类型创建后不允许修改"),

    @Schema(description = "CONTROL_UNIT_SESSION_TYPE_INVALID_FOR_ROLE")
    CONTROL_UNIT_SESSION_TYPE_INVALID_FOR_ROLE("basis.40076", ErrorKind.INVALID_ARGUMENT, "仅 USER 会话类型的控制单元可分配给角色"),

    @Schema(description = "APPLICATION_SELF_ACTIVATE_ADMIN_REQUIRED")
    APPLICATION_SELF_ACTIVATE_ADMIN_REQUIRED("basis.40077", ErrorKind.INVALID_ARGUMENT, "仅租户管理员可以开通应用"),

    @Schema(description = "APPLICATION_AUTHORIZATION_MISSING")
    APPLICATION_AUTHORIZATION_MISSING("basis.40080", ErrorKind.INVALID_ARGUMENT, "目标应用尚未开通或授权已停用"),

    @Schema(description = "ANONYMOUS_ENTRY_UNAVAILABLE")
    ANONYMOUS_ENTRY_UNAVAILABLE("basis.40081", ErrorKind.FAILED_PRECONDITION, "接入码不可用"),

    @Schema(description = "CUSTOMER_DOMAIN_UNIT_SCOPE_ILLEGAL")
    CUSTOMER_DOMAIN_UNIT_SCOPE_ILLEGAL("basis.40082", ErrorKind.INVALID_ARGUMENT, "客户交付范围只能关联客户功能或永久功能"),

    @Schema(description = "FILE_NOT_FOUND")
    FILE_NOT_FOUND("basis.40083", ErrorKind.NOT_FOUND, "文件不存在"),

    @Schema(description = "FILE_TOO_LARGE")
    FILE_TOO_LARGE("basis.40084", ErrorKind.PAYLOAD_TOO_LARGE, "文件超过 {0:max}"),

    @Schema(description = "FILE_MULTIPART_UNSUPPORTED")
    FILE_MULTIPART_UNSUPPORTED("basis.40085", ErrorKind.FAILED_PRECONDITION, "当前存储不支持分片上传"),

    @Schema(description = "FILE_LINK_INVALID")
    FILE_LINK_INVALID("basis.40086", ErrorKind.PERMISSION_DENIED, "链接无效或已过期"),

    @Schema(description = "FILE_SIGN_KEY_MISSING")
    FILE_SIGN_KEY_MISSING("basis.40087", ErrorKind.FAILED_PRECONDITION, "未配置文件链接签名密钥"),

    @Schema(description = "FILE_UPLOAD_INVALID")
    FILE_UPLOAD_INVALID("basis.40088", ErrorKind.PERMISSION_DENIED, "上传凭证无效或已过期"),

    @Schema(description = "FILE_PART_INVALID")
    FILE_PART_INVALID("basis.40089", ErrorKind.INVALID_ARGUMENT, "分片不合法"),

    @Schema(description = "FILE_STORAGE_FAILED")
    FILE_STORAGE_FAILED("basis.50206", ErrorKind.INTERNAL, "文件存储读写失败"),

    @Schema(description = "FILE_STORAGE_UNAVAILABLE")
    FILE_STORAGE_UNAVAILABLE("basis.40090", ErrorKind.FAILED_PRECONDITION, "存储不可用：{0:storageId}"),

    @Schema(description = "FILE_STORAGE_IN_USE")
    FILE_STORAGE_IN_USE("basis.40091", ErrorKind.FAILED_PRECONDITION, "存储仍有文件引用，无法删除"),

    @Schema(description = "FILE_IMPORT_REJECTED")
    FILE_IMPORT_REJECTED("basis.40092", ErrorKind.INVALID_ARGUMENT, "导入地址不被允许"),

    @Schema(description = "FILE_IMPORT_FAILED")
    FILE_IMPORT_FAILED("basis.40093", ErrorKind.FAILED_PRECONDITION, "按地址导入失败");

    private final String code;

    private final ErrorKind kind;

    private final String messageTemplate;

    /**
     * 构造系统错误码
     *
     * @param code            错误码（遵循4xxx客户端错误，5xxx服务器错误）
     * @param kind            语义类别
     * @param messageTemplate 消息模板（支持{0:param}顺序占位符或{key}键值对占位符）
     */
    BasisErrorCode(String code, ErrorKind kind, String messageTemplate) {
        this.code = code;
        this.kind = kind;
        this.messageTemplate = messageTemplate;
    }

    @Override
    public String code() {
        return code;
    }

    @Override
    public ErrorKind kind() {
        return kind;
    }

    @Override
    public String messageTemplate() {
        return messageTemplate;
    }
}
