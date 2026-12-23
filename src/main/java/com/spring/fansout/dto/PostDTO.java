package com.spring.fansout.dto;

import com.spring.fansout.models.User;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PostDTO {

    private String id;

    private UserDTO author;

    private String content;

    private Instant postCreatedAt;


}
