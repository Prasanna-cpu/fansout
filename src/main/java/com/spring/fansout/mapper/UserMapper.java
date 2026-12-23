package com.spring.fansout.mapper;

import com.spring.fansout.dto.UserDTO;
import com.spring.fansout.models.User;

public class UserMapper {

    public static UserDTO mapToUserDTO(User user){
        UserDTO userDTO = new UserDTO();

        userDTO.setId(user.getId());
        userDTO.setRole(user.getRole());
        userDTO.setFullName(user.getFullName());
        userDTO.setEmail(user.getEmail());
        userDTO.setPassword(user.getPassword());
        if(user.getBio() != null){
            userDTO.setBio(user.getBio());
        }
        else{
            userDTO.setBio("");
        }

        userDTO.setHandle(user.getHandle());
        if(userDTO.getHotUser() == null){
            userDTO.setHotUser(false);
        }
        else{
            userDTO.setHotUser(user.getHotUser());
        }

        return userDTO;

    }

    public static User mapToUser(UserDTO userDTO){

        User user = new User();

        if(userDTO.getId() != null){
            user.setId(userDTO.getId());
        }

        user.setEmail(userDTO.getEmail());
        user.setFullName(userDTO.getFullName());
        user.setPassword(userDTO.getPassword());
        user.setRole(userDTO.getRole());

        user.setBio(userDTO.getBio());
        user.setHotUser(userDTO.getHotUser());
        user.setHandle(userDTO.getHandle());

        return user;

    }

}
