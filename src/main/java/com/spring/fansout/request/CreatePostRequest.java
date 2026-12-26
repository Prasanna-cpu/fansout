package com.spring.fansout.request;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreatePostRequest {

    @NotBlank(message = "Idempotency Key must not be blank")
    private String idempotencyKey;

    @NotBlank()
    private String authorId;

    @NotBlank
    @Size(max = 500)
    private String content;
}
