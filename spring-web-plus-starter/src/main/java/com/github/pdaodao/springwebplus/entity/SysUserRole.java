package com.github.pdaodao.springwebplus.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.github.pdaodao.springwebplus.base.frame.TableFieldIndex;
import lombok.Data;

@Data
@TableName(value = "sys_user_role", autoResultMap = true)
public class SysUserRole extends BaseEntity {
    /**
     * 用户id
     */
    @TableFieldIndex
    private String userId;

    /**
     * 角色id
     */
    @TableFieldIndex
    private String roleId;

    @TableField(exist = false)
    private String roleName;

    @TableField(exist = false)
    private String roleTitle;

    public SysRole toRole(){
        final SysRole sysRole = new SysRole();
        sysRole.setId(getRoleId());
        sysRole.setName(getRoleName());
        sysRole.setTitle(getRoleTitle());
        return sysRole;
    }
}