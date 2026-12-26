package com.spring.fansout.response;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class FollowingResponse {
    public String followerId;
    public List<String> targetUserIds;
    public Integer totalFollowing;
}
