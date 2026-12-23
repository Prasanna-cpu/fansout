package com.spring.fansout.service;


import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class FeedMetricsService {

    private final MeterRegistry meterRegistry;

    public long startTimer(){
        return System.nanoTime();
    }

    public void recordHomeFeedRequest(
            Long startAtNanos, String cacheOutCome,
            String mergeMode, Boolean hasNextCursor, Integer itemsReturned
    ){
        Timer.builder("fansout.feed.home.latency")
                .description("Metrics for home feed request")
                .tag("cache_outcome", cacheOutCome)
                .tag("merge_mode", mergeMode)
                .tag("has_next_cursor", hasNextCursor.toString())
                .tag("items_returned", itemsReturned.toString())
                .register(meterRegistry)
                .record(System.nanoTime() - startAtNanos, TimeUnit.NANOSECONDS);

        Counter.builder("fansout.feed.home.requests")
                .description("Home Feed Requests")
                .tag("cache_outcome", cacheOutCome)
                .tag("merge_mode", mergeMode)
                .tag("has_next_cursor", hasNextCursor.toString())
                .tag("items_returned", itemsReturned.toString())
                .register(meterRegistry)
                .increment();

        DistributionSummary.builder("fansout.feed.home.items_returned")
                .description("Distribution of items returned in home feed requests")
                .tag("cache_outcome", cacheOutCome)
                .tag("merge_mode", mergeMode)
                .tag("has_next_cursor", hasNextCursor.toString())
                .register(meterRegistry)
                .record(itemsReturned);

        if(hasNextCursor){
            meterRegistry.counter("fansout.feed.home.has_next_cursor", "cache_outcome", cacheOutCome, "merge_mode", mergeMode).increment();
        }
    }

    public void recordHomeFeedRequestPageSize(Integer requestedLimit, Integer normalizedPageSize){
        DistributionSummary.builder("fansout.feed.home.requested_page_size")
                .description("Distribution of requested page sizes for home feed requests")
                .baseUnit("items")
                .tag("requested_limit", String.valueOf(requestedLimit))
                .register(meterRegistry)
                .record(requestedLimit);
    }

    public void recordUserFeedRequest(Long startedAtNanos, Boolean hasNextCursor, Integer itemsReturned){
        Timer.builder("fansout.feed.user.latency")
                .description("Metrics for user feed request")
                .tag("has_next_cursor", hasNextCursor.toString())
                .tag("items_returned", itemsReturned.toString())
                .register(meterRegistry)
                .record(System.nanoTime() - startedAtNanos, TimeUnit.NANOSECONDS);

        Counter.builder("fansout.feed.user.requests")
                .description("User Feed Requests")
                .tag("has_next_cursor", hasNextCursor.toString())
                .tag("items_returned", itemsReturned.toString())
                .register(meterRegistry)
                .increment();

        DistributionSummary.builder("fansout.feed.user.items_returned")
                .description("Distribution of items returned in user feed requests")
                .tag("has_next_cursor", hasNextCursor.toString())
                .register(meterRegistry)
                .record(itemsReturned);

        if(hasNextCursor){
            meterRegistry.counter("fansout.feed.user.has_next_cursor").increment();
        }
    }

    public void recordUserFeedRequestPageSize(Integer requestedLimit, Integer normalizedPageSize){
        DistributionSummary.builder("fansout.feed.user.requested_page_size")
                .description("Distribution of requested page sizes for user feed requests")
                .baseUnit("items")
                .tag("requested_limit", String.valueOf(requestedLimit))
                .register(meterRegistry)
                .record(requestedLimit);
    }

    public void recordHomeFeedCacheLookup(String outcome){
        meterRegistry.counter("fansout.feed.home.cache.lookups", "outcome", outcome).increment();
    }

    public void recordHomeFeedMerge(String mode, Integer baseItemsUsed, Integer hotItemsUsed){
        meterRegistry.counter("fansout.feed.home.merge", "mode", mode).increment();
        meterRegistry.summary("fansout.feed.home.merge.base_items").record(baseItemsUsed);
        meterRegistry.summary("fansout.feed.home.merge.hot_items").record(hotItemsUsed);
    }

    public void recordFollowRequest(Long startedAtNanos, String action, Boolean createdRelation) {
        Timer.builder("fansout.follows.latency")
                .description("Follow and unfollow request latency")
                .tag("action", action)
                .tag("changed_state", String.valueOf(createdRelation))
                .register(meterRegistry)
                .record(System.nanoTime() - startedAtNanos, TimeUnit.NANOSECONDS);

        Counter.builder("fansout.follows.requests")
                .description("Follow and unfollow requests")
                .tag("action", action)
                .tag("changed_state", String.valueOf(createdRelation))
                .register(meterRegistry)
                .increment();
    }

    public void recordServiceErrors(String operation, String statusCode){
        Counter.builder("fansout.service.errors")
                .description("Service-level errors by operation and status code")
                .tag("operation", operation)
                .tag("status", statusCode)
                .register(meterRegistry)
                .increment();
    }

    public void recordDeliveryPath(String deliveryPath) {
        meterRegistry.counter("fansout.feed.delivery.path", "path", deliveryPath).increment();
    }

    public void recordCacheMutation(String action) {
        meterRegistry.counter("fasnout.feed.cache.mutations", "action", action).increment();
    }

    public void recordPostCreation(Long startedAtNanos, String authorType, String idempotencyOutcome) {
        Timer.builder("fansout.posts.create.latency")
                .description("Post creation latency")
                .tag("author_type", authorType)
                .tag("idempotency_outcome", idempotencyOutcome)
                .register(meterRegistry)
                .record(System.nanoTime() - startedAtNanos, TimeUnit.NANOSECONDS);

        Counter.builder("fansout.posts.create.requests")
                .description("Post creation requests")
                .tag("author_type", authorType)
                .tag("idempotency_outcome", idempotencyOutcome)
                .register(meterRegistry)
                .increment();
    }

    public void recordAsyncWorkerRetry(String operationName) {
        meterRegistry.counter("fansout.feed.async.worker.retries", "operation", operationName).increment();
    }

    public void recordAsyncWorkerDeadLetter(String operationName) {
        meterRegistry.counter("fasnout.feed.async.worker.dead_letter", "operation", operationName).increment();
    }



}
