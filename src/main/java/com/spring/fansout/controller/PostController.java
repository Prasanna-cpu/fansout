package com.spring.fansout.controller;


import com.spring.fansout.dto.PostDTO;
import com.spring.fansout.models.Post;
import com.spring.fansout.request.CreatePostRequest;
import com.spring.fansout.response.ApiResponse;
import com.spring.fansout.response.PostResponse;
import com.spring.fansout.service.FeedService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.micrometer.observation.autoconfigure.ObservationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final FeedService feedService;

    @PostMapping("/create")
    public ResponseEntity<ApiResponse> createPostHandler(@Valid @RequestBody CreatePostRequest request){
        PostResponse response = feedService.createPost(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new ApiResponse(
                        "Post created",
                        response,
                        HttpStatus.CREATED,
                        HttpStatus.CREATED.value()
                )
        );
    }

    @GetMapping("/{postId}")
    public ResponseEntity<ApiResponse> getPostHandler(@PathVariable String postId){
        PostDTO postDTO = feedService.getPost(postId);
        return ResponseEntity.status(HttpStatus.OK).body(
                new ApiResponse(
                        "Post acquired",
                        postDTO,
                        HttpStatus.OK,
                        HttpStatus.OK.value()
                )
        );
    }



}
