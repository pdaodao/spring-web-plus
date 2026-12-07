package com.github.pdaodao.springwebplus.service;

import com.github.pdaodao.springwebplus.dao.SysMenuDao;
import com.github.pdaodao.springwebplus.entity.SysMenu;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
@CacheConfig(cacheNames = "SysMenu")
public class SysMenuService {
    private final SysMenuDao sysMenuDao;

    @CacheEvict(allEntries = true)
    public SysMenu save(final SysMenu sysMenu){
        sysMenuDao.save(sysMenu);
        return sysMenu;
    }

    public SysMenu getById(final String id){
        return sysMenuDao.getById(id);
    }

    @CacheEvict(allEntries = true)
    public Boolean deleteById(final String id){
        return sysMenuDao.deleteById(id);
    }

    @Cacheable
    public List<SysMenu> allList(){
        return sysMenuDao.infoList();
    }

    @Cacheable(key = "#p0")
    public List<SysMenu> roleMenus(final String roleId){
        final List<SysMenu> sysMenus = sysMenuDao.byRoleId(roleId);
        return sysMenus;
    }

    @CacheEvict(key = "#p0")
    public void roleMenuClear(final String roleId){
    }
}
