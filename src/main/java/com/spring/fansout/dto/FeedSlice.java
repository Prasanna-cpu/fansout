package com.spring.fansout.dto;

import com.spring.fansout.response.FeedItemResponse;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class FeedSlice {
    private List<FeedItemResponse> items;
    private Boolean hasMore;
}
