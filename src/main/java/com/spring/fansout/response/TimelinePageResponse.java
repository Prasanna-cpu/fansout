package com.spring.fansout.response;


import com.spring.fansout.enums.TimelineMode;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class TimelinePageResponse {
    private String timeLineOwnerId;
    private TimelineMode mode;
    private Integer totalItems;
    private List<TimelinePageResponse> items;
    private String nextCursor;
}
