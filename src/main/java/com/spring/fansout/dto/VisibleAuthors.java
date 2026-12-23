package com.spring.fansout.dto;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class VisibleAuthors {
    private Set<String> allAuthorIds;
    private Set<String> hotAuthorIds;
    private Set<String> nonHotAuthorIds;
}
