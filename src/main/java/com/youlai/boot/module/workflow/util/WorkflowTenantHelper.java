package com.youlai.boot.module.workflow.util;

import com.youlai.boot.framework.tenant.TenantContextHolder;

/**
 * 工作流租户上下文工具
 *
 * <p>Flowable 的租户隔离走引擎原生 {@code TENANT_ID_} 列，<b>不经</b> MyBatis-Plus 拦截器
 * （ACT_* 已在 {@code TenantAccessHandler} 按前缀排除，原因见该类注释）。
 * 因此每一次「部署 / 启动 / 查询」都必须显式带上当前租户，否则会跨租户读到别人的流程。</p>
 *
 * <p>引擎的租户标识是 String，本项目以租户 ID 的十进制串与之对应。</p>
 *
 * @author Ray.Hao
 * @since 4.6.0
 */
public final class WorkflowTenantHelper {

    private WorkflowTenantHelper() {
    }

    /**
     * 当前租户在 Flowable 中的租户标识
     *
     * <p><b>⚠️ 返回 null 是 fail-open 的</b>：Flowable 的查询映射写成
     * {@code <if test="tenantId != null"> and TENANT_ID_ = #{tenantId} </if>}（已核对
     * {@code org/flowable/db/mapping/entity/*.xml}），传 null 时<b>整条租户条件被跳过</b>，
     * 即跨租户返回数据。因此调用方必须保证存在租户上下文。</p>
     *
     * <p>能天然拿到上下文的场景：所有工作流 HTTP 端点（{@code TenantContextFilter} 从
     * SecurityContext / Token / 请求域名解析后写入）。</p>
     *
     * <p>拿不到上下文的场景只有两处，均已有意处理：</p>
     * <ul>
     *   <li>{@code WorkflowDemoInitializer} —— 启动期无请求上下文，须<b>逐个租户</b>设置
     *       上下文后再部署，不能直接调用本方法的结果；</li>
     *   <li>{@code ProcessCompletedListener} —— 引擎回调线程，按 processInstanceId 直查，
     *       <b>不叠加</b>租户条件（叠加反而会因上下文缺失而查不到）。</li>
     * </ul>
     *
     * @return 当前租户标识；无上下文时返回 null（= 不过滤，调用方自负其责）
     */
    public static String currentTenantId() {
        Long tenantId = TenantContextHolder.getTenantId();
        return tenantId == null ? null : String.valueOf(tenantId);
    }
}
