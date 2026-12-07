package com.github.pdaodao.springwebplus.pojo;

import com.github.pdaodao.springwebplus.entity.SysMenu;
import com.github.pdaodao.springwebplus.entity.SysRole;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 用户权限快照：角色 + 菜单树
 *
 * 与用户信息（RichUserInfo）分开返回，便于分别缓存：
 * 用户信息基本不变，权限随角色/菜单配置变化，失效频率完全不同。
 */
@Data
@Schema(description = "用户权限快照")
public class UserPermissionVO {
    @Schema(description = "角色列表")
    private List<SysRole> roles;

    @Schema(description = "菜单树（已按角色过滤）")
    private List<SysMenu> menus;
}
