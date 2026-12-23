package com.spring.fansout.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class FeedItemResponse {
    public String postId;
    public String authorId;
    public String authorHandle;
    public String authorName;
    public String content;
    public Instant createdAt;
    public Double rankingScore;
    public String deliveryStrategy;
    public String rankingReason;


}
