package com.youlai.boot.auth.session.controller;

import com.youlai.boot.auth.session.service.AuthSessionService;
import com.youlai.boot.common.annotation.Log;
import com.youlai.boot.common.enums.ActionTypeEnum;
import com.youlai.boot.common.enums.LogModuleEnum;
import com.youlai.boot.common.result.Result;
import com.youlai.boot.framework.security.model.TokenPair;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录态管理接口
 *
 * @author Ray.Hao
 * @since 4.8.0
 */
@Tag(name = "01.认证中心")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthSessionController {

    private final AuthSessionService authSessionService;

    @Operation(summary = "切换租户")
    @PostMapping("/switch-tenant")
    public Result<TokenPair> switchTenant(
            @Parameter(description = "目标租户ID") @RequestParam Long tenantId
    ) {
        return Result.success(authSessionService.switchTenant(tenantId));
    }

    @Operation(summary = "退出登录")
    @DeleteMapping("/logout")
    @Log(module = LogModuleEnum.LOGIN, value = ActionTypeEnum.LOGOUT)
    public Result<Void> logout() {
        authSessionService.logout();
        return Result.success();
    }

    @Operation(summary = "刷新令牌")
    @PostMapping("/refresh-token")
    public Result<TokenPair> refreshToken(
            @RequestBody @Valid RefreshTokenRequest request
    ) {
        return Result.success(authSessionService.refreshToken(request.refreshToken()));
    }

    public record RefreshTokenRequest(
            @NotBlank(message = "刷新令牌不能为空") @Size(max = 128, message = "刷新令牌长度不合法")
            @Schema(description = "刷新令牌") String refreshToken) {
    }

}
