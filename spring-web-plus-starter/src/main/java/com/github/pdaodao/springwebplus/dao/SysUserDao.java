package com.github.pdaodao.springwebplus.dao;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.github.pdaodao.springwebplus.base.dao.BaseDao;
import com.github.pdaodao.springwebplus.base.query.QueryBuilder;
import com.github.pdaodao.springwebplus.entity.SysRole;
import com.github.pdaodao.springwebplus.entity.SysUser;
import com.github.pdaodao.springwebplus.entity.SysUserRole;
import com.github.pdaodao.springwebplus.mapper.SysUserMapper;
import com.github.pdaodao.springwebplus.query.SysUserQuery;
import com.github.pdaodao.springwebplus.tool.data.MapList;
import com.github.pdaodao.springwebplus.tool.util.DateTimeUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class SysUserDao extends BaseDao<SysUserMapper, SysUser> {
    @Autowired
    private SysRoleDao roleDao;

    /**
     * 用户详情（登录用）, 带角色
     * @param id
     * @param username
     * @return
     */
    public SysUser infoWithRole(final String id, final String username) {
        final SysUser sysUser = getOne(QueryBuilder.lambda(SysUser.class)
                .eq(SysUser::getId, id)
                .eq(SysUser::getUsername, username).build());
        if(sysUser != null){
            final List<SysUserRole> userRoles = baseMapper.userRoleList(ListUtil.list(false, sysUser.getId()));
            final List<SysRole> list = new ArrayList<>();
            sysUser.setRoleList(list);
            for(final SysUserRole ur: userRoles){
                list.add(ur.toRole());
            }
        }
        return sysUser;
    }

    public SysUser byWxid(final String wxOpenid){
        return baseMapper.selectOne(QueryBuilder.lambda(SysUser.class)
                .eq(SysUser::getWxid, wxOpenid)
                .build());
    }

    /**
     * 用户分页列表 可按角色过滤 带角色信息
     */
    public List<SysUser> listWithRoles(final SysUserQuery query) {
        final List<SysUser> users = baseMapper.listByRole(query);
        if (CollUtil.isEmpty(users)){
            return users;
        }
        final List<String> userIds = users.stream().map(t -> t.getId()).collect(Collectors.toList());
        final List<SysUserRole> userRoleList = baseMapper.userRoleList(userIds);
        final MapList<String, SysRole> map = new MapList<>();
        for(final SysUserRole ur: userRoleList){
            map.add(ur.getUserId(), ur.toRole());
        }
        for(final SysUser u: users){
            u.setRoleList(map.get(u.getId()));
        }
        return users;
    }

    /** 重置密码：同时更新盐值与密码更新时间 */
    public boolean resetPassword(final String userId, final String password, final String salt){
        return update(Wrappers.lambdaUpdate(SysUser.class)
                .set(SysUser::getPassword, password)
                .set(SysUser::getSalt, salt)
                .set(SysUser::getPwdUpdateTime, DateTimeUtil.now())
                .set(SysUser::getUpdateTime, DateTimeUtil.now())
                .eq(SysUser::getId, userId));
    }

    public Boolean updatePassword(final String userId, final String password){
        return update(Wrappers.lambdaUpdate(SysUser.class)
                .set(SysUser::getPassword, password)
                .set(SysUser::getPwdUpdateTime, DateTimeUtil.now())
                .set(SysUser::getUpdateTime, DateTimeUtil.now())
                .eq(SysUser::getId, userId));
    }

    public boolean updateLoginTime(String id, final String ip) {
        return update(Wrappers.lambdaUpdate(SysUser.class)
                .set(SysUser::getLastLoginTime, DateTimeUtil.now())
                .set(SysUser::getLoginIp, ip)
                .eq(SysUser::getId, id));
    }
}
