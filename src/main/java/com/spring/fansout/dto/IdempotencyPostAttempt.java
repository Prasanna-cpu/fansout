package com.spring.fansout.dto;


import com.spring.fansout.models.PostCreationRequest;
import com.spring.fansout.response.PostResponse;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Optional;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class IdempotencyPostAttempt {
    private Optional<PostCreationRequest> requestRecord;
    private Optional<PostResponse> replayedResponse;
    private Boolean isProgress;
}
