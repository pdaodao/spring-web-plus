package com.github.pdaodao.springwebplus.base.config;

import com.github.pdaodao.springwebplus.base.service.TokenStore;
import com.github.pdaodao.springwebplus.base.service.impl.RedisTokenStore;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * 检测到 Redis 配置（spring.data.redis.host）时自动启用 RedisTokenStore。
 *
 * <p>使用 @Primary 确保即使 DbTokenStore / LocalTokenStore 同时存在，
 * LoginUtil 中按类型获取的也是 RedisTokenStore。</p>
 */
@AutoConfiguration(before = TokenStoreConfig.class)
@ConditionalOnProperty("spring.data.redis.host")
public class RedisTokenStoreConfig {

    @Bean
    @Primary
    public TokenStore redisTokenStore(final SysConfigProperties configProperties) {
        return new RedisTokenStore(configProperties);
    }
}
