package backend.common.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;

import java.time.Duration;
import java.util.Map;

@Configuration
@EnableCaching
public class CacheConfig {

    @Value("${weather.cache.ttl-minutes:60}")
    private long ttlMinutes;

    @Value("${astronomy.cache.ttl-hours:24}")
    private long astronomyTtlHours;

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
        var jsonSerializer = RedisSerializationContext.SerializationPair
            .fromSerializer(new TypedJsonRedisSerializer());

        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofMinutes(ttlMinutes))
            .serializeValuesWith(jsonSerializer);

        RedisCacheConfiguration astronomyConfig = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofHours(astronomyTtlHours))
            .serializeValuesWith(jsonSerializer);

        Map<String, RedisCacheConfiguration> perCacheConfigs = Map.of(
            "astronomy-constellations", astronomyConfig,
            "astronomy-featured", astronomyConfig,
            "astronomy-constellation-detail", astronomyConfig,
            "astronomy-stars", astronomyConfig,
            "astronomy-lines", astronomyConfig,
            "astronomy-catalog", astronomyConfig
        );

        return RedisCacheManager.builder(factory)
            .cacheDefaults(defaultConfig)
            .withInitialCacheConfigurations(perCacheConfigs)
            .build();
    }

    /** Jackson default-typing 기반 JSON 직렬화. @class 필드로 타입 정보를 보존한다. */
    private static class TypedJsonRedisSerializer implements RedisSerializer<Object> {

        private final ObjectMapper objectMapper = new ObjectMapper()
            .findAndRegisterModules()
            .activateDefaultTyping(
                LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY
            );

        @Override
        public byte[] serialize(Object value) throws SerializationException {
            if (value == null) return null;
            try {
                return objectMapper.writeValueAsBytes(value);
            } catch (Exception e) {
                throw new SerializationException("JSON 직렬화 실패", e);
            }
        }

        @Override
        public Object deserialize(byte[] bytes) throws SerializationException {
            if (bytes == null || bytes.length == 0) return null;
            try {
                return objectMapper.readValue(bytes, Object.class);
            } catch (Exception e) {
                throw new SerializationException("JSON 역직렬화 실패", e);
            }
        }
    }
}
