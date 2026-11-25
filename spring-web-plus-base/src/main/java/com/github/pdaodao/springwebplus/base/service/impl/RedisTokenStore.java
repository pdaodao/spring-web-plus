package com.github.pdaodao.springwebplus.base.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.github.pdaodao.springwebplus.base.config.SysConfigProperties;
import com.github.pdaodao.springwebplus.base.pojo.TokenInfo;
import com.github.pdaodao.springwebplus.base.service.TokenStore;
import com.github.pdaodao.springwebplus.base.util.RedisUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 基于 Redis 的 TokenStore
 *
 * <p>token 以 JSON 字符串存储，并按 auth-expire 设置绝对过期时间（与 LoginUtil.isTokenExpired 的判断口径一致）。
 * 同时维护 user -&gt; token 集合，供登录时清理该用户的历史 token。</p>
 */
public class RedisTokenStore implements TokenStore {

    private static final String TOKEN_PREFIX = "auth:token:";
    private static final String USER_TOKENS_PREFIX = "auth:user:tokens:";

    private final SysConfigProperties sysConfig;

    public RedisTokenStore(SysConfigProperties sysConfig) {
        this.sysConfig = sysConfig;
    }

    @Override
    public TokenInfo byToken(final String token) throws Exception {
        if (StrUtil.isBlank(token)) {
            return null;
        }
        return RedisUtils.get(tokenKey(token), TokenInfo.class);
    }

    @Override
    public List<TokenInfo> byUserId(final String userId) throws Exception {
        if (StrUtil.isBlank(userId)) {
            return null;
        }
        final Set<Object> tokens = RedisUtils.sMembers(userTokensKey(userId));
        if (CollUtil.isEmpty(tokens)) {
            return null;
        }
        final List<TokenInfo> result = new ArrayList<>();
        for (Object t : tokens) {
            final TokenInfo info = byToken(String.valueOf(t));
            if (info != null) {
                result.add(info);
            }
        }
        return result;
    }

    @Override
    public void removeToken(final String token) throws Exception {
        if (StrUtil.isBlank(token)) {
            return;
        }
        final TokenInfo info = byToken(token);
        RedisUtils.evict(tokenKey(token));
        if (info != null && StrUtil.isNotBlank(info.getUserId())) {
            RedisUtils.sRemove(userTokensKey(info.getUserId()), token);
        }
    }

    @Override
    public void storeToken(final String token, final TokenInfo tokenInfo) throws Exception {
        if (StrUtil.isBlank(token) || tokenInfo == null) {
            return;
        }
        final int ttl = sysConfig.authExpireSeconds();
        RedisUtils.put(tokenKey(token), tokenInfo, ttl, TimeUnit.SECONDS);
        if (StrUtil.isNotBlank(tokenInfo.getUserId())) {
            final String userKey = userTokensKey(tokenInfo.getUserId());
            RedisUtils.sAdd(userKey, token);
            RedisUtils.expire(userKey, ttl, TimeUnit.SECONDS);
        }
    }

    private static String tokenKey(final String token) {
        return TOKEN_PREFIX + token;
    }

    private static String userTokensKey(final String userId) {
        return USER_TOKENS_PREFIX + userId;
    }
}
