package com.github.pdaodao.springwebplus.dao;

import cn.hutool.core.util.ObjectUtil;
import com.github.pdaodao.springwebplus.base.dao.BaseDao;
import com.github.pdaodao.springwebplus.base.query.QueryBuilder;
import com.github.pdaodao.springwebplus.base.util.RequestUtil;
import com.github.pdaodao.springwebplus.entity.SysRole;
import com.github.pdaodao.springwebplus.mapper.SysRoleMapper;
import com.github.pdaodao.springwebplus.query.SysRoleQuery;
import com.github.pdaodao.springwebplus.tool.util.Preconditions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;


@Component
public class SysRoleDao extends BaseDao<SysRoleMapper, SysRole> {
    @Autowired
    private SysRoleMenuDao roleMenuDao;

    public List<SysRole> infoList(final SysRoleQuery query) {
        final List<SysRole> list = list(QueryBuilder.lambda(SysRole.class)
                .eq(SysRole::getTeamId, RequestUtil.getTeamOrDefault())
                .eq(SysRole::getIsSystem, query.getIsSystem())
                .like(query.getQ(), SysRole::getTitle, SysRole::getName)
                .build());
        return list;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean saveWithMenu(final SysRole role){
        super.save(role);
        roleMenuDao.saveRoleMenus(role.getId(), role.getMenuIds());
        return true;
    }

    public SysRole info(final String id){
        if (id == null) return null;
        final SysRole role = getById(id);
        if (role == null) return null;
        role.setMenuIds(roleMenuDao.roleMenuIds(id));
        return role;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    protected void saveCheck(SysRole entity, boolean isInsert) {
        final SysRole old = getOne(QueryBuilder.lambda(SysRole.class)
                .eq(SysRole::getTitle, entity.getTitle())
                .eq(SysRole::getTeamId, entity.getTeamId()).build());
        if (old != null) {
            Preconditions.checkArgument(ObjectUtil.equals(entity.getId(), old.getId()), "名称已存在");
        }
    }
}
