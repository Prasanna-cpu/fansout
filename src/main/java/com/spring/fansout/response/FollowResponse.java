package com.spring.fansout.response;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class FollowResponse {
    private String followerId;
    private String targetUserId;
    private Boolean following;
    private Integer totalFollowing;
}
