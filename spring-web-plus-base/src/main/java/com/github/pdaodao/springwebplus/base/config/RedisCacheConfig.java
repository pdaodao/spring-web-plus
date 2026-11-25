package com.github.pdaodao.springwebplus.base.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import lombok.AllArgsConstructor;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.time.Duration;

@Configuration
@ConditionalOnClass(RedisConnectionFactory.class)
@AutoConfigureAfter(RedisAutoConfiguration.class)
@ConditionalOnProperty("spring.data.redis.host")
@AllArgsConstructor
public class RedisCacheConfig {
    final SysConfigProperties config;

    /**
     * 只提供缓存配置，让 Spring Boot 的缓存自动配置据此创建 cacheManager。
     * 不再自行声明名为 cacheManager 的 bean，避免与 Boot 自带的 bean 同名冲突。
     */
    @Bean
    public RedisCacheConfiguration redisCacheConfiguration(
            final Jackson2JsonRedisSerializer<Object> jackson2JsonRedisSerializer) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(config.getRedisTTL()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(jackson2JsonRedisSerializer));
    }

    @Bean
    public Jackson2JsonRedisSerializer<Object> jackson2JsonRedisSerializer(final ObjectMapper objectMapper) {
        // 复制 Spring Boot 管理的 ObjectMapper（已注册 JavaTimeModule 等），避免 new ObjectMapper() 不支持 LocalDateTime，
        // 同时避免修改原对象污染全局 JSON 行为
        final ObjectMapper redisObjectMapper = objectMapper.copy();
        redisObjectMapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
        redisObjectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        redisObjectMapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
        redisObjectMapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);

        // 白名单：仅允许本项目包与 JDK 集合类，避免 @class 指向任意类造成反序列化 RCE。
        // 集合类必须放行，因为 @Cacheable 常缓存 List/Map，其具体实现（ArrayList/LinkedHashMap）会写入 @class
        final BasicPolymorphicTypeValidator validator = BasicPolymorphicTypeValidator.builder()
                .allowIfSubType("com.github.pdaodao")
                .allowIfSubType("java.util.")
                .build();
        redisObjectMapper.activateDefaultTyping(validator, ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY);

        return new Jackson2JsonRedisSerializer<>(redisObjectMapper, Object.class);
    }
}
