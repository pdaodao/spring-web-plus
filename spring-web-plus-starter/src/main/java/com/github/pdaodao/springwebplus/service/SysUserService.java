package com.github.pdaodao.springwebplus.service;

import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.github.pdaodao.springwebplus.base.query.QueryBuilder;
import com.github.pdaodao.springwebplus.dao.SysRoleDao;
import com.github.pdaodao.springwebplus.dao.SysUserDao;
import com.github.pdaodao.springwebplus.dao.SysUserRoleDao;
import com.github.pdaodao.springwebplus.entity.SysRole;
import com.github.pdaodao.springwebplus.entity.SysUser;
import com.github.pdaodao.springwebplus.entity.SysUserRole;
import com.github.pdaodao.springwebplus.pojo.UserPassword;
import com.github.pdaodao.springwebplus.query.SysUserQuery;
import com.github.pdaodao.springwebplus.tool.util.DateTimeUtil;
import com.github.pdaodao.springwebplus.tool.util.Preconditions;
import com.github.pdaodao.springwebplus.util.PasswordUtil;
import lombok.AllArgsConstructor;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@AllArgsConstructor
@CacheConfig(cacheNames = "sysUser")
public class SysUserService {
    private final SysUserDao sysUserDao;
    private final SysRoleDao roleDao;
    private final SysUserRoleDao userRoleDao;

    public SysUser infoByUsername(final String username){
        Preconditions.checkNotBlank(username, "username is blank.");
        return sysUserDao.infoWithRole(null, username);
    }


    @Cacheable(key = "#p0")
    public SysUser infoWithRole(final String id) {
        return sysUserDao.infoWithRole(id, null);
    }


    public SysUser byWxid(final String wxOpenid){
        return sysUserDao.byWxid(wxOpenid);
    }


    /**
     * 添加/修改 用户
     *
     * @param sysUser
     * @return
     */
    @CacheEvict(key = "#p0.id", condition = "#p0 != null and #p0.id != null")
    public boolean saveUser(final SysUser sysUser) {
        if (sysUser.getId() == null) {
            Preconditions.checkNotBlank(sysUser.getPassword(), "密码为空.");
            final String salt = RandomUtil.randomString(6);
            sysUser.setSalt(salt);
            String password = PasswordUtil.encrypt(sysUser.getPassword(), salt);
            sysUser.setPassword(password);
        } else {
            sysUser.setPassword(null);
        }
        sysUserDao.save(sysUser);
        // 用户角色关联：roleList 不为空时全量覆盖（传空列表即清空角色）
        if (sysUser.getRoleList() != null) {
            userRoleDao.remove(Wrappers.lambdaQuery(SysUserRole.class)
                    .eq(SysUserRole::getUserId, sysUser.getId()));
            for (final SysRole role : sysUser.getRoleList()) {
                if (role == null || role.getId() == null) continue;
                final SysUserRole ur = new SysUserRole();
                ur.setUserId(sysUser.getId());
                ur.setRoleId(role.getId());
                userRoleDao.save(ur);
            }
        }
        return true;
    }

    /**
     * 删除用户（同时清理用户-角色关联）
     *
     * @param id
     * @return
     */
    @CacheEvict(key = "#p0", condition = "#p0 != null")
    public boolean deleteById(final String id) {
        userRoleDao.remove(Wrappers.lambdaQuery(SysUserRole.class)
                .eq(SysUserRole::getUserId, id));
        return sysUserDao.removeById(id);
    }

    /**
     * 用户信息
     *
     * @param id
     * @return
     */
    public SysUser getById(final String id) {
        return sysUserDao.getById(id);
    }


    /** 用户分页列表，带角色信息，支持 roleId 过滤 */
    public List<SysUser> listWithRoles(final SysUserQuery query) {
        return sysUserDao.listWithRoles(query);
    }

    /**
     * 修改密码
     *
     * @param sysUser
     * @return
     */
    @CacheEvict(key = "#p0")
    public boolean updatePassword(final String userId, final String password) {
        return sysUserDao.updatePassword(userId, password);
    }

    /** 管理员重置密码：重新生成盐值后加密存储 */
    @CacheEvict(key = "#p0")
    public boolean resetPassword(final String userId, final String password) {
        Preconditions.checkNotBlank(userId, "用户id不能为空");
        Preconditions.checkNotBlank(password, "密码不能为空");
        final String salt = RandomUtil.randomString(6);
        return sysUserDao.resetPassword(userId, PasswordUtil.encrypt(password, salt), salt);
    }

    @Async
    public void updateLoginTime(String id, final String ip) {
        sysUserDao.updateLoginTime(id, ip);
    }
}
