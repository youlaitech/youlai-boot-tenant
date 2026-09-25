package com.youlai.boot.system.adapter.log;

import com.youlai.boot.framework.tenant.TenantContextHolder;
import com.youlai.boot.framework.web.log.OperationLog;
import com.youlai.boot.framework.web.log.OperationLogPort;
import com.youlai.boot.system.converter.LogConverter;
import com.youlai.boot.system.model.entity.SysLog;
import com.youlai.boot.system.service.LogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 操作日志适配器
 * <p>实现 {@link OperationLogPort}，落库 sys_log</p>
 *
 * @author Ray.Hao
 * @since 4.7.0
 */
@Component
@RequiredArgsConstructor
public class OperationLogAdapter implements OperationLogPort {

    private final LogService logService;
    private final LogConverter logConverter;

    /**
     * 记录操作日志
     *
     * <p>日志在独立线程池中落库，租户上下文由切面带过来，这里显式写入 tenant_id；
     * 线程内拿不到租户上下文时（定时任务、未登录请求）跳过租户过滤，避免拦截器补租户条件失败。</p>
     */
    @Override
    public void record(OperationLog operationLog) {
        Long tenantId = TenantContextHolder.getTenantId();
        boolean ignoreTenantBefore = TenantContextHolder.isIgnoreTenant();
        try {
            if (tenantId == null) {
                TenantContextHolder.setIgnoreTenant(true);
            }
            SysLog entity = logConverter.toEntity(operationLog);
            // sys_log 不参与自动填充，租户需要手动写入
            entity.setTenantId(tenantId);
            logService.save(entity);
        } finally {
            TenantContextHolder.setIgnoreTenant(ignoreTenantBefore);
        }
    }
}
