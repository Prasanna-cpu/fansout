package com.spring.fansout.controller;


import com.spring.fansout.request.LoginRequest;
import com.spring.fansout.request.RegisterRequest;
import com.spring.fansout.response.ApiResponse;
import com.spring.fansout.response.LoginResponse;
import com.spring.fansout.response.RegisterResponse;
import com.spring.fansout.service.AuthenticationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationService authenticationService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse> registerHandler(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse response = authenticationService.registerUser(request);

        return ResponseEntity.status(HttpStatus.OK).body(
                new ApiResponse(
                        "User Registered Successfully",
                        response,
                        HttpStatus.OK,
                        HttpStatus.OK.value()
                )
        );
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse> loginHandler(@Valid @RequestBody LoginRequest request){
        LoginResponse response = authenticationService.loginUser(request);

        return ResponseEntity.status(HttpStatus.OK).body(
                new ApiResponse(
                        "User Logged In Successfully",
                        response,
                        HttpStatus.OK,
                        HttpStatus.OK.value()
                )
        );
    }
}
