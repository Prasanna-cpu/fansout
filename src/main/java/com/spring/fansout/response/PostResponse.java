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
public class PostResponse {
    private String id;
    private String authorId;
    private String authorHandle;
    private String authorName;
    private String content;
    private Instant postCreatedAt;
}
