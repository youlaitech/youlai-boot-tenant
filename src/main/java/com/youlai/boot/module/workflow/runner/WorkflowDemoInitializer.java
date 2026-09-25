package com.youlai.boot.module.workflow.runner;

import com.youlai.boot.framework.tenant.TenantContextHolder;
import com.youlai.boot.module.workflow.config.ConditionalOnWorkflowEnabled;
import com.youlai.boot.module.workflow.service.WorkflowDemoService;
import com.youlai.boot.system.model.entity.Tenant;
import com.youlai.boot.system.service.TenantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 演示流程启动初始化器
 *
 * <p>委托 {@link WorkflowDemoService} 幂等初始化，重置能力由管理端接口提供。
 * 由 workflow.demo.enabled 控制（默认关闭），置 true 后启动时初始化演示流程</p>
 *
 * @author Ray.Hao
 * @since 4.9.0
 */
@ConditionalOnWorkflowEnabled
@Component
@ConditionalOnProperty(name = "workflow.demo.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class WorkflowDemoInitializer implements ApplicationRunner {

    private final WorkflowDemoService workflowDemoService;
    private final TenantService tenantService;

    /**
     * 按租户逐个初始化演示流程
     *
     * <p>启动期没有请求上下文（{@code TenantContextFilter} 未参与），而 Flowable 的租户条件
     * 在 tenantId 为 null 时会被整条跳过（见 {@code WorkflowTenantHelper} 类注释）。
     * 若直接调用，部署出来的流程会挂在空租户下，业务租户既看不到也用不了 ——
     * 故此处显式遍历租户，逐个设置上下文后部署。</p>
     *
     * <p>单个租户失败只记日志，不阻断其余租户与应用启动。</p>
     */
    @Override
    public void run(ApplicationArguments args) {
        for (Tenant tenant : tenantService.list()) {
            try {
                TenantContextHolder.setTenantId(tenant.getId());
                workflowDemoService.initIfAbsent();
            } catch (Exception e) {
                log.error("租户[{}]演示流程初始化失败，已跳过", tenant.getId(), e);
            } finally {
                TenantContextHolder.clear();
            }
        }
    }

}
