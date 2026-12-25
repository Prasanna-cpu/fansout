package com.spring.fansout.controller;


import com.spring.fansout.response.ApiResponse;
import com.spring.fansout.response.TimelinePageResponse;
import com.spring.fansout.service.FeedService;
import lombok.RequiredArgsConstructor;
import org.hibernate.validator.internal.constraintvalidators.bv.time.past.AbstractPastInstantBasedValidator;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/feed")
public class FeedController {

    private final FeedService feedService;

    @GetMapping("/home-feed")
    public ResponseEntity<ApiResponse> getHomeFeedHandler(
            @RequestParam(value = "userId") String userId,
            @RequestParam(value = "cursor", required = false) String cursor,
            @RequestParam(defaultValue = "5") Integer limit
    ){
        TimelinePageResponse timelinePageResponse = feedService.getHomeFeed(userId, cursor, limit);
        return ResponseEntity.status(HttpStatus.OK).body(
                new ApiResponse(
                        "Home Feed fetched successfully",
                        timelinePageResponse,
                        HttpStatus.OK,
                        HttpStatus.OK.value()
                )
        );
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse> getUserFeedHandler(
            @PathVariable String userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "5") int limit
    ){
        TimelinePageResponse timelinePageResponse = feedService.getUserFeed(userId, cursor, limit);
        return ResponseEntity.status(HttpStatus.OK).body(
                new ApiResponse(
                        "User Feed fetched successfully",
                        timelinePageResponse,
                        HttpStatus.OK,
                        HttpStatus.OK.value()
                )
        );
    }

}
