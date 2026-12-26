package com.spring.fansout.service;


import com.spring.fansout.response.TimelinePageResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class FeedCacheService {
    public static final Integer DEFAULT_PAGE_SIZE=5;
    private static final Duration HOME_FEED_TTL = Duration.ofMinutes(5);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final FeedMetricsService feedMetricsService;


    @CircuitBreaker(name = "feedCache", fallbackMethod = "cacheHomeFeedFallback")
    private void writeHomeFeed(TimelinePageResponse timelinePageResponse){
        try{
            String payload = objectMapper.writeValueAsString(timelinePageResponse);
            redisTemplate.opsForValue().set(homeFeedKey(timelinePageResponse.getTimeLineOwnerId()),payload, HOME_FEED_TTL);
        }
        catch (Exception e){
            log.info("Something wrong with redis while fetch for userId {}, {}", timelinePageResponse.getTimeLineOwnerId(), e.getMessage());

        }
    }

    private void cacheHomeFeedFallback(TimelinePageResponse timelinePageResponse, Throwable t) {
        log.warn("feedCache circuit breaker — cacheHomeFeed degraded for userId={}: {}", timelinePageResponse.getTimeLineOwnerId(), t.getMessage());
    }

    public void cacheHomeFeed(TimelinePageResponse tpResponse) {
        writeHomeFeed(tpResponse);
        feedMetricsService.recordCacheMutation("write_first_page");
    }

    @CircuitBreaker(name = "feedCache", fallbackMethod = "evictHomeFeedFallback")
    public void evictHomeFeed(String userId) {
        redisTemplate.delete(homeFeedKey(userId));
        feedMetricsService.recordCacheMutation("evict");
    }

    private String homeFeedKey(String userId) {
        return "feed:home:" + userId;
    }

    @CircuitBreaker(name = "feedCache", fallbackMethod = "getHomeFeedFallback")
    public Optional<TimelinePageResponse> getHomeFeed(String userId) {

        String payload = redisTemplate.opsForValue().get(homeFeedKey(userId));
        if (payload == null) return Optional.empty();

        try{
            return Optional.of(objectMapper.readValue(payload, TimelinePageResponse.class));
        }
        catch (Exception e){
            log.info("Something wrong with redis while fetch for userId {}, {}", userId, e.getMessage());
            return Optional.empty();
        }
    }

    private Optional<TimelinePageResponse> getHomeFeedFallback(String userId, Throwable t) {
        log.warn("feedCache circuit breaker — getHomeFeed degraded for userId={}: {}", userId, t.getMessage());
        return Optional.empty();
    }
}
