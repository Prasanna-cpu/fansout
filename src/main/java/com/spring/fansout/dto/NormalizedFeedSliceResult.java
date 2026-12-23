package com.spring.fansout.dto;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class NormalizedFeedSliceResult {
    private FeedSlice slice;
    private String cacheOutcome;
}
