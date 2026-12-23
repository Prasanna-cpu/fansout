package com.spring.fansout.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.spring.fansout.enums.UserRoles;
import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity(name = "users")
public class User extends BaseEntity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "password", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    @Column(name = "role", nullable = false)
    @Enumerated(EnumType.STRING)
    private UserRoles role;

    @Column(nullable = false, unique = true)
    private String handle;

    @Column(nullable = true)
    private String bio;

    @Column(nullable = true)
    private Boolean hotUser = false;


}
