package com.spring.fansout.controller;


import com.spring.fansout.response.ApiResponse;
import com.spring.fansout.response.FollowResponse;
import com.spring.fansout.response.FollowingResponse;
import com.spring.fansout.service.FeedService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/follow")
@RequiredArgsConstructor
public class FollowController {

    private final FeedService feedService;

    @GetMapping("/get-following")
    public ResponseEntity<ApiResponse> getFollowingHandler(@RequestParam String followerId){
        FollowingResponse followingResponse = feedService.getFollowing(followerId);
        return ResponseEntity.status(HttpStatus.OK).body(
                new ApiResponse(
                        "Following fetched",
                        followingResponse,
                        HttpStatus.OK,
                        HttpStatus.OK.value()
                )
        );
    }

    @PostMapping("/{userId}")
    public ResponseEntity<ApiResponse> followHandler(@RequestParam String followerId, @PathVariable String userId){
        FollowResponse followResponse = feedService.follow(followerId, userId);
        return ResponseEntity.status(HttpStatus.OK).body(
                new ApiResponse(
                        "Followed",
                        followResponse,
                        HttpStatus.OK,
                        HttpStatus.OK.value()
                )
        );
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<ApiResponse> unfollowHandler(@RequestParam String followerId, @PathVariable String userId){
        FollowResponse followResponse = feedService.unfollow(followerId, userId);
        return ResponseEntity.status(HttpStatus.OK).body(
                new ApiResponse(
                        "Un Followed",
                        followResponse,
                        HttpStatus.OK,
                        HttpStatus.OK.value()
                )
        );
    }

}
