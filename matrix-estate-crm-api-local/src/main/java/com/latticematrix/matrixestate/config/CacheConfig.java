package com.latticematrix.matrixestate.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching // This enables the caching functionality
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        // "usersCache" must match the name you used in @Cacheable("usersCache")
        return new ConcurrentMapCacheManager("usersCache");
    }
}