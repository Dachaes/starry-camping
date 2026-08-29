package backend.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;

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

        var typeValidator = BasicPolymorphicTypeValidator.builder()
                .allowIfSubType("backend.")
                .allowIfSubType("java.util.")
                .build();

        var jsonSerializer =
                RedisSerializationContext.SerializationPair.fromSerializer(
                        GenericJacksonJsonRedisSerializer.builder()
                                .enableDefaultTyping(typeValidator)
                                .build()
                );

        RedisCacheConfiguration defaultConfig =
                RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(Duration.ofMinutes(ttlMinutes))
                        .serializeValuesWith(jsonSerializer);

        RedisCacheConfiguration astronomyConfig =
                RedisCacheConfiguration.defaultCacheConfig()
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
}