package com.github.pdaodao.springwebplus.controller;

import com.github.pdaodao.springwebplus.base.auth.Permission;
import com.github.pdaodao.springwebplus.base.util.IdUtil;
import com.github.pdaodao.springwebplus.entity.SysMenu;
import com.github.pdaodao.springwebplus.service.SysMenuService;
import com.github.pdaodao.springwebplus.tool.util.BeanUtils;
import com.github.pdaodao.springwebplus.util.Constant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@Slf4j
@RestController
@Tag(name = "系统菜单")
@RequestMapping(Constant.ApiPrefix + "/menu")
@AllArgsConstructor
public class SysMenuController {
    private final SysMenuService sysMenuService;

    @PostMapping("/save")
    @Operation(summary = "保存系统菜单")
    @Permission("sys:menu:save")
    public SysMenu addSysMenu(@Valid @RequestBody SysMenu menu) {
        sysMenuService.save(menu);
        return menu;
    }

    @PostMapping("/delete/{id}")
    @Operation(summary = "删除系统菜单")
    @Permission("sys:menu:save")
    public Boolean deleteSysMenu(@PathVariable(name = "id") String id) {
        return sysMenuService.deleteById(id);
    }

    @GetMapping("/info/{id}")
    @Operation(summary = "系统菜单详情")
    @Permission("sys:menu:info")
    public SysMenu getSysMenu(@PathVariable(name = "id") String id) {
        return sysMenuService.getById(id);
    }

    @GetMapping("/tree")
    @Operation(summary = "树形列表")
    @Permission("sys:menu:list")
    public List<SysMenu> menuTree() {
        final List<SysMenu> list = BeanUtils.copyToList(sysMenuService.allList(), SysMenu.class);
        return IdUtil.toTree(list, SysMenu::getId, SysMenu::getPid);
    }
}
