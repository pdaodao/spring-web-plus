package com.github.pdaodao.springwebplus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.github.pdaodao.springwebplus.entity.SysUser;
import com.github.pdaodao.springwebplus.entity.SysUserRole;
import com.github.pdaodao.springwebplus.query.SysUserQuery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.Collection;
import java.util.List;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
    /** 用户分页列表：按用户分页、可按角色过滤 */
    List<SysUser> listByRole(final SysUserQuery query);

    List<SysUserRole> userRoleList(@Param("userIds") final Collection<String> userIds);
}