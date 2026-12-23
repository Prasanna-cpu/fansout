package com.spring.fansout.service;


import com.spring.fansout.repository.UserRepository;
import com.spring.fansout.response.TimelinePageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = {
        Exception.class,
        RuntimeException.class
}, readOnly = true)
@Slf4j
public class FeedService  {

    private final UserRepository userRepository;
    private final FeedMetricsService feedMetricsService;

    private TimelinePageResponse getHomeFeed(String userId, String cursor, Integer limit){
        long startAtNanos = feedMetricsService.startTimer();

    }

}
