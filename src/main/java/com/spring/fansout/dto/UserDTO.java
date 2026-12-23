package com.spring.fansout.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.spring.fansout.enums.UserRoles;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class UserDTO {

    private String id;

    private String email;

    private String fullName;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    private UserRoles role;

    private String handle;

    private String bio;

    private Boolean hotUser = false;

}
