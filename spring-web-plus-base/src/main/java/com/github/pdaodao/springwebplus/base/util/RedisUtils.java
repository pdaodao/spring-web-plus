package com.github.pdaodao.springwebplus.base.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Redis 操作工具类（基于 Spring Data Redis 的 StringRedisTemplate）
 *
 * <p>value 统一以字符串存储：String / 基本类型原样存，对象通过容器中的 Jackson2JsonRedisSerializer
 * 转成带类型信息的 JSON 文本。{@link #get(String)} 返回原始字符串，{@link #get(String, Class)} 负责反序列化成对象。</p>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@SuppressWarnings(value = {"unchecked"})
public class RedisUtils {

    private static final String REDIS_TEMPLATE_BEAN = "stringRedisTemplate";

    /**
     * 获取底层 StringRedisTemplate，便于扩展更复杂的操作
     */
    public static StringRedisTemplate getRedisTemplate() {
        return SpringUtil.getBean(REDIS_TEMPLATE_BEAN, StringRedisTemplate.class);
    }

    /**
     * 复用 RedisCacheConfig 中已配置好（开启 default typing）的 Jackson 序列化器
     */
    private static Jackson2JsonRedisSerializer<Object> jsonSerializer() {
        return (Jackson2JsonRedisSerializer<Object>) SpringUtil.getBean(Jackson2JsonRedisSerializer.class);
    }

    /**
     * 把任意值转成可存入 Redis 的字符串：简单类型原样存，对象转 JSON
     */
    private static String serialize(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String) {
            return (String) value;
        }
        if (value instanceof Number || value instanceof Boolean || value instanceof Character || value instanceof Enum<?>) {
            return value.toString();
        }
        return new String(jsonSerializer().serialize(value), StandardCharsets.UTF_8);
    }

    /**
     * 把取出的字符串还原成对象：JSON 对象/数组反序列化，其余按原字符串返回
     */
    private static Object deserialize(String value) {
        if (value == null) {
            return null;
        }
        final String trimmed = value.trim();
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            try {
                return jsonSerializer().deserialize(value.getBytes(StandardCharsets.UTF_8));
            } catch (Exception e) {
                return value;
            }
        }
        return value;
    }

    /**
     * 把取出的字符串还原成指定类型：简单类型直接转换，其余按 JSON 反序列化
     */
    private static <T> T deserialize(String value, Class<T> type) {
        if (value == null) {
            return null;
        }
        if (type == String.class) {
            return (T) value;
        }
        if (type == Integer.class || type == int.class) {
            return (T) Integer.valueOf(value);
        }
        if (type == Long.class || type == long.class) {
            return (T) Long.valueOf(value);
        }
        if (type == Double.class || type == double.class) {
            return (T) Double.valueOf(value);
        }
        if (type == Float.class || type == float.class) {
            return (T) Float.valueOf(value);
        }
        if (type == Boolean.class || type == boolean.class) {
            return (T) Boolean.valueOf(value);
        }
        final Object obj = jsonSerializer().deserialize(value.getBytes(StandardCharsets.UTF_8));
        return obj == null ? null : type.cast(obj);
    }

    private static String[] toStrings(Object[] values) {
        if (values == null) {
            return new String[0];
        }
        final String[] arr = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            arr[i] = serialize(values[i]);
        }
        return arr;
    }

    // ---------------------------------------------------------------------
    // 通用 / String
    // ---------------------------------------------------------------------

    /**
     * 获取缓存值（原始字符串；对象请用 get(key, Class) 读取）
     */
    public static String get(String key) {
        return getRedisTemplate().opsForValue().get(key);
    }

    /**
     * 获取缓存值并反序列化为指定类型
     */
    public static <T> T get(String key, Class<T> type) {
        return deserialize(get(key), type);
    }

    /**
     * 获取缓存值的字符串形式（同 get）
     */
    public static String getStr(String key) {
        return get(key);
    }

    /**
     * 保存缓存值（永不过期）：String / 基本类型原样存，对象存 JSON
     */
    public static void put(String key, Object value) {
        getRedisTemplate().opsForValue().set(key, serialize(value));
    }

    /**
     * 保存缓存值并指定过期时间
     */
    public static void put(String key, Object value, long timeout, TimeUnit unit) {
        getRedisTemplate().opsForValue().set(key, serialize(value), timeout, unit);
    }

    /**
     * 保存缓存值并指定过期时间
     */
    public static void put(String key, Object value, Duration timeout) {
        getRedisTemplate().opsForValue().set(key, serialize(value), timeout);
    }

    /**
     * 仅当 key 不存在时保存（SETNX），常用于分布式锁
     *
     * @return 是否设置成功
     */
    public static Boolean setIfAbsent(String key, Object value) {
        return getRedisTemplate().opsForValue().setIfAbsent(key, serialize(value));
    }

    /**
     * 仅当 key 不存在时保存，同时指定过期时间
     *
     * @return 是否设置成功
     */
    public static Boolean setIfAbsent(String key, Object value, long timeout, TimeUnit unit) {
        return getRedisTemplate().opsForValue().setIfAbsent(key, serialize(value), timeout, unit);
    }

    /**
     * 删除一个或多个 key
     *
     * @return 删除的 key 数量
     */
    public static Long evict(String... keys) {
        if (keys == null || keys.length == 0) {
            return 0L;
        }
        final Set<String> keySet = new HashSet<>();
        for (String key : keys) {
            keySet.add(key);
        }
        return getRedisTemplate().delete(keySet);
    }

    /**
     * 判断 key 是否存在
     */
    public static Boolean hasKey(String key) {
        return getRedisTemplate().hasKey(key);
    }

    /**
     * 设置 key 的过期时间
     */
    public static Boolean expire(String key, long timeout, TimeUnit unit) {
        return getRedisTemplate().expire(key, timeout, unit);
    }

    /**
     * 获取 key 的剩余过期时间（秒）
     * <p>-1 表示永不过期，-2 表示 key 不存在</p>
     */
    public static Long getExpire(String key) {
        return getRedisTemplate().getExpire(key);
    }

    /**
     * 移除 key 的过期时间，使其永不过期
     */
    public static Boolean persist(String key) {
        return getRedisTemplate().persist(key);
    }

    /**
     * 按匹配模式查找 key（使用 SCAN，避免 KEYS 阻塞）
     *
     * @param pattern 匹配模式，如 {@code cache:*}
     */
    public static Set<String> keys(String pattern) {
        final Set<String> result = new HashSet<>();
        final ScanOptions options = ScanOptions.scanOptions().match(pattern).count(1000).build();
        final StringRedisTemplate template = getRedisTemplate();
        final RedisSerializer<?> keySerializer = template.getKeySerializer();
        try (Cursor<byte[]> cursor = template.executeWithStickyConnection(connection -> connection.scan(options))) {
            while (cursor.hasNext()) {
                final Object key = keySerializer.deserialize(cursor.next());
                if (key != null) {
                    result.add(key.toString());
                }
            }
        }
        return result;
    }

    /**
     * 按匹配模式批量删除 key（使用 SCAN，避免 KEYS 阻塞）
     *
     * @return 删除的 key 数量
     */
    public static Long delete(String pattern) {
        final Set<String> keySet = keys(pattern);
        return keySet.isEmpty() ? 0L : getRedisTemplate().delete(keySet);
    }

    // ---------------------------------------------------------------------
    // 数值增减
    // ---------------------------------------------------------------------

    /**
     * 数值加 1
     */
    public static Long increment(String key) {
        return getRedisTemplate().opsForValue().increment(key);
    }

    /**
     * 数值增加指定整数
     */
    public static Long increment(String key, long delta) {
        return getRedisTemplate().opsForValue().increment(key, delta);
    }

    /**
     * 数值增加指定浮点数
     */
    public static Double increment(String key, double delta) {
        return getRedisTemplate().opsForValue().increment(key, delta);
    }

    /**
     * 数值减 1
     */
    public static Long decrement(String key) {
        return increment(key, -1L);
    }

    /**
     * 数值减少指定整数
     */
    public static Long decrement(String key, long delta) {
        return increment(key, -delta);
    }

    /**
     * 数值减少指定浮点数
     */
    public static Double decrement(String key, double delta) {
        return increment(key, -delta);
    }

    /** {@link #increment(String)} 的简写 */
    public static Long inc(String key) {
        return increment(key);
    }

    /** {@link #increment(String, long)} 的简写 */
    public static Long inc(String key, long delta) {
        return increment(key, delta);
    }

    /** {@link #decrement(String)} 的简写 */
    public static Long desc(String key) {
        return decrement(key);
    }

    /** {@link #decrement(String, long)} 的简写 */
    public static Long desc(String key, long delta) {
        return decrement(key, delta);
    }

    // ---------------------------------------------------------------------
    // Hash
    // ---------------------------------------------------------------------

    public static void hPut(String key, String hashKey, Object value) {
        getRedisTemplate().opsForHash().put(key, hashKey, serialize(value));
    }

    public static void hPutAll(String key, Map<String, ?> map) {
        if (map == null) {
            return;
        }
        final Map<String, String> values = new LinkedHashMap<>();
        for (Map.Entry<String, ?> entry : map.entrySet()) {
            values.put(entry.getKey(), serialize(entry.getValue()));
        }
        getRedisTemplate().opsForHash().putAll(key, values);
    }

    public static Object hGet(String key, String hashKey) {
        return deserialize((String) getRedisTemplate().opsForHash().get(key, hashKey));
    }

    public static <T> T hGet(String key, String hashKey, Class<T> type) {
        return deserialize((String) getRedisTemplate().opsForHash().get(key, hashKey), type);
    }

    public static Map<Object, Object> hGetAll(String key) {
        final Map<Object, Object> raw = getRedisTemplate().opsForHash().entries(key);
        final Map<Object, Object> result = new LinkedHashMap<>();
        for (Map.Entry<Object, Object> entry : raw.entrySet()) {
            result.put(entry.getKey(), deserialize((String) entry.getValue()));
        }
        return result;
    }

    public static Long hDelete(String key, Object... hashKeys) {
        return getRedisTemplate().opsForHash().delete(key, hashKeys);
    }

    public static Boolean hHasKey(String key, String hashKey) {
        return getRedisTemplate().opsForHash().hasKey(key, hashKey);
    }

    public static Long hIncrement(String key, String hashKey, long delta) {
        return getRedisTemplate().opsForHash().increment(key, hashKey, delta);
    }

    public static Double hIncrement(String key, String hashKey, double delta) {
        return getRedisTemplate().opsForHash().increment(key, hashKey, delta);
    }

    public static Long hSize(String key) {
        return getRedisTemplate().opsForHash().size(key);
    }

    public static Set<Object> hKeys(String key) {
        return getRedisTemplate().opsForHash().keys(key);
    }

    public static List<Object> hValues(String key) {
        final List<Object> raw = getRedisTemplate().opsForHash().values(key);
        final List<Object> result = new ArrayList<>();
        for (Object value : raw) {
            result.add(deserialize((String) value));
        }
        return result;
    }

    // ---------------------------------------------------------------------
    // List
    // ---------------------------------------------------------------------

    public static Long lPush(String key, Object... values) {
        return getRedisTemplate().opsForList().leftPushAll(key, toStrings(values));
    }

    public static Long rPush(String key, Object... values) {
        return getRedisTemplate().opsForList().rightPushAll(key, toStrings(values));
    }

    public static Object lPop(String key) {
        return deserialize(getRedisTemplate().opsForList().leftPop(key));
    }

    public static Object rPop(String key) {
        return deserialize(getRedisTemplate().opsForList().rightPop(key));
    }

    public static List<Object> lRange(String key, long start, long end) {
        final List<String> raw = getRedisTemplate().opsForList().range(key, start, end);
        if (raw == null) {
            return null;
        }
        final List<Object> result = new ArrayList<>();
        for (String value : raw) {
            result.add(deserialize(value));
        }
        return result;
    }

    public static Long lSize(String key) {
        return getRedisTemplate().opsForList().size(key);
    }

    // ---------------------------------------------------------------------
    // Set
    // ---------------------------------------------------------------------

    public static Long sAdd(String key, Object... values) {
        return getRedisTemplate().opsForSet().add(key, toStrings(values));
    }

    public static Set<Object> sMembers(String key) {
        final Set<String> raw = getRedisTemplate().opsForSet().members(key);
        if (raw == null) {
            return null;
        }
        final Set<Object> result = new HashSet<>();
        for (String value : raw) {
            result.add(deserialize(value));
        }
        return result;
    }

    public static Boolean sIsMember(String key, Object value) {
        return getRedisTemplate().opsForSet().isMember(key, serialize(value));
    }

    public static Long sRemove(String key, Object... values) {
        return getRedisTemplate().opsForSet().remove(key, toStrings(values));
    }

    public static Long sSize(String key) {
        return getRedisTemplate().opsForSet().size(key);
    }

    public static Object sPop(String key) {
        return deserialize(getRedisTemplate().opsForSet().pop(key));
    }

    // ---------------------------------------------------------------------
    // ZSet
    // ---------------------------------------------------------------------

    public static Boolean zAdd(String key, Object value, double score) {
        return getRedisTemplate().opsForZSet().add(key, serialize(value), score);
    }

    public static Set<Object> zRange(String key, long start, long end) {
        return deserializeSet(getRedisTemplate().opsForZSet().range(key, start, end));
    }

    public static Set<Object> zReverseRange(String key, long start, long end) {
        return deserializeSet(getRedisTemplate().opsForZSet().reverseRange(key, start, end));
    }

    public static Double zScore(String key, Object value) {
        return getRedisTemplate().opsForZSet().score(key, serialize(value));
    }

    public static Long zRank(String key, Object value) {
        return getRedisTemplate().opsForZSet().rank(key, serialize(value));
    }

    public static Long zRemove(String key, Object... values) {
        return getRedisTemplate().opsForZSet().remove(key, toStrings(values));
    }

    public static Double zIncrementScore(String key, Object value, double delta) {
        return getRedisTemplate().opsForZSet().incrementScore(key, serialize(value), delta);
    }

    public static Long zSize(String key) {
        return getRedisTemplate().opsForZSet().size(key);
    }

    private static Set<Object> deserializeSet(Set<String> raw) {
        if (raw == null) {
            return null;
        }
        final Set<Object> result = new HashSet<>();
        for (String value : raw) {
            result.add(deserialize(value));
        }
        return result;
    }
}
