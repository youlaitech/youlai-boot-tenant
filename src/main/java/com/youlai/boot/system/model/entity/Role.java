package com.youlai.boot.system.model.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.youlai.boot.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * 角色实体
 *
 * @author Ray.Hao
 * @since 2024/6/23
 */
@TableName("sys_role")
@Getter
@Setter
public class Role extends BaseEntity {

    // 角色名称
    private String name;

    private String code;

    // 显示顺序
    private Integer sort;

    // 角色状态(1-正常 0-停用)
    private Integer status;

    private Integer dataScope;

    private Long createBy;

    private Long updateBy;

    // 是否删除(0-否 1-是)
    private Integer isDeleted;

}