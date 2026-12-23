package com.spring.fansout.service;


import com.spring.fansout.response.TimelinePageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class FeedCacheService {
    public static final Integer DEFAULT_PAGE_SIZE=5;

    public void cacheHomeFeed(TimelinePageResponse tpResponse) {
        //TODO: implement cacheHomeFeed
    }

    public Optional<TimelinePageResponse> getHomeFeed(String userId) {
        //TODO: implement getHomeFeed

        return Optional.of(new TimelinePageResponse());
    }
}
