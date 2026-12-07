package com.github.pdaodao.springwebplus.controller;

import cn.hutool.core.collection.CollUtil;
import com.github.pdaodao.springwebplus.base.auth.IgnoreLogin;
import com.github.pdaodao.springwebplus.base.auth.LoginUtil;
import com.github.pdaodao.springwebplus.base.pojo.RichUserInfo;
import com.github.pdaodao.springwebplus.base.pojo.CurrentUserInfo;
import com.github.pdaodao.springwebplus.base.pojo.LoginUserInfo;
import com.github.pdaodao.springwebplus.base.pojo.TokenInfo;
import com.github.pdaodao.springwebplus.base.util.IdUtil;
import com.github.pdaodao.springwebplus.base.util.RequestUtil;
import com.github.pdaodao.springwebplus.entity.SysMenu;
import com.github.pdaodao.springwebplus.entity.SysRole;
import com.github.pdaodao.springwebplus.entity.SysUser;
import com.github.pdaodao.springwebplus.pojo.UserPassword;
import com.github.pdaodao.springwebplus.pojo.UserPermissionVO;
import com.github.pdaodao.springwebplus.service.LoginService;
import com.github.pdaodao.springwebplus.service.SysMenuService;
import com.github.pdaodao.springwebplus.service.SysUserService;
import com.github.pdaodao.springwebplus.tool.util.BeanUtils;
import com.github.pdaodao.springwebplus.tool.util.Preconditions;
import com.github.pdaodao.springwebplus.util.Constant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@Tag(name = "用户登录")
@RequestMapping(Constant.ApiPrefix + "/login")
@AllArgsConstructor
public class SysLoginController {
    private final LoginService loginService;
    private final SysUserService sysUserService;
    private final SysMenuService menuService;

    @PostMapping
    @IgnoreLogin
    @Operation(summary = "登录")
    public CurrentUserInfo login(@Valid @RequestBody LoginUserInfo loginInfo, HttpServletResponse response) throws Exception{
        final CurrentUserInfo userInfo = loginService.login(loginInfo);
        final TokenInfo tokenInfo = new TokenInfo();
        tokenInfo.setUserId(userInfo.getId());
        tokenInfo.setUsername(userInfo.getUsername());
        tokenInfo.setUserNickname(userInfo.getUserNickname());
        tokenInfo.setAvatar(userInfo.getAvatar());
        tokenInfo.setWxid(userInfo.getWxid());
        tokenInfo.setDevice("PC");
        LoginUtil.login(tokenInfo);
        userInfo.setToken(tokenInfo.getToken());
        RequestUtil.setCurrentUser(userInfo);
        return userInfo;
    }

    @GetMapping("profile")
    @Operation(summary = "当前用户信息（不含菜单，菜单走 /permissions）")
    public RichUserInfo profile() {
        final CurrentUserInfo currentUserInfo = RequestUtil.getCurrentUser();
        Preconditions.checkNotNull(currentUserInfo, "请重新登录.");
        final RichUserInfo rr = new RichUserInfo();
        BeanUtils.copyProperties(currentUserInfo, rr);
        final SysUser sysUser = sysUserService.infoWithRole(currentUserInfo.getId());
        rr.setUserNickname(sysUser.getNickname());
        rr.setUsername(sysUser.getUsername());
        rr.setAvatar(sysUser.getAvatar());
        rr.setRoles(sysUser.getRoleList());
        return rr;
    }

    @GetMapping("permissions")
    @Operation(summary = "当前用户权限快照（角色 + 菜单树，按用户缓存）")
    public UserPermissionVO permissions() {
        final CurrentUserInfo currentUserInfo = RequestUtil.getCurrentUser();
        Preconditions.checkNotNull(currentUserInfo, "请重新登录.");
        final SysUser sysUser = sysUserService.infoWithRole(currentUserInfo.getId());
        final UserPermissionVO ret = new UserPermissionVO();
        ret.setRoles(sysUser.getRoleList());
        if(CollUtil.isNotEmpty(sysUser.getRoleList())){
            final List<SysMenu> list = new ArrayList<>();
            for(final SysRole role: sysUser.getRoleList()){
                final List<SysMenu> menus =  menuService.roleMenus(role.getId());
                list.addAll(menus);
            }
            ret.setMenus(IdUtil.toTree(list, SysMenu::getPid, SysMenu::getId));
        }
        return ret;
    }

    @PostMapping("/logout")
    @Operation(summary = "退出登录")
    public Boolean logout(HttpServletResponse response) throws Exception{
        final TokenInfo tokenInfo = LoginUtil.logout();
        if(tokenInfo == null){
            return false;
        }
        loginService.logout(RequestUtil.getCurrentUser());
        return true;
    }

    @Operation(summary = "修改密码")
    @PostMapping("/updatePassword")
    public Boolean updatePassword(@Valid @RequestBody UserPassword userPassword) {
        userPassword.setUserId(RequestUtil.getUserId());
        return loginService.updatePassword(userPassword);
    }
}
