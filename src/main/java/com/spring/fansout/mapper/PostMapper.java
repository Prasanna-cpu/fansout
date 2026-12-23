package com.spring.fansout.mapper;

import com.spring.fansout.dto.PostDTO;
import com.spring.fansout.models.Post;

public class PostMapper {

    public static PostDTO mapToPostDTO(Post post){
        PostDTO postDTO = new PostDTO();

        postDTO.setId(post.getId());
        postDTO.setContent(post.getContent());
        postDTO.setPostCreatedAt(post.getPostCreatedAt());

        if(post.getAuthor() != null){
            postDTO.setAuthor(UserMapper.mapToUserDTO(post.getAuthor()));
        }

        return postDTO;
    }



}
