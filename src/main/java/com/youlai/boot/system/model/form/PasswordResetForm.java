package com.youlai.boot.system.model.form;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 重置密码表单
 *
 * @author youlai.tech
 * @since 2026/9/3
 */
@Schema(description = "重置密码表单")
@Data
public class PasswordResetForm {

    @Schema(description = "新密码")
    private String password;
}