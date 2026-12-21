package com.g2rain.basis.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

/**
 * 按会话主体类型发布的 API 权限快照。
 */
@Setter
@Getter
@NoArgsConstructor
@Schema(description = "会话 API 权限快照 VO")
public class SessionApiPermissionVo {

    @Schema(description = "会话主体类型")
    private String sessionType;

    @Schema(description = "机构标识；MEMBER、ANONYMOUS 快照必填")
    private Long organId;

    @Schema(description = "该租户 MEMBER / ANONYMOUS 权限版本（单调递增）；其他类型为 0")
    private Long version;

    @Schema(description = "resource_api.id 列表；非机构级会话（如 PASSPORT）使用")
    private List<Long> apiIds;

    @Schema(description = "应用 ID → resource_api.id 列表；MEMBER / ANONYMOUS 机构级快照使用")
    private Map<Long, List<Long>> appApiIds;

    @Schema(description = "启用中的匿名接入码 ID 列表；仅 ANONYMOUS 快照携带")
    private List<Long> entryIds;
}
