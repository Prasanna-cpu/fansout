package com.spring.fansout.service;


import com.spring.fansout.dto.UserDTO;
import com.spring.fansout.enums.UserRoles;
import com.spring.fansout.exception.BadRequestException;
import com.spring.fansout.exception.ConflictingResourcesException;
import com.spring.fansout.exception.UnauthorizedAccessException;
import com.spring.fansout.jwt.JWTProvider;
import com.spring.fansout.mapper.UserMapper;
import com.spring.fansout.models.User;
import com.spring.fansout.repository.UserRepository;
import com.spring.fansout.request.LoginRequest;
import com.spring.fansout.request.RegisterRequest;
import com.spring.fansout.response.LoginResponse;
import com.spring.fansout.response.RegisterResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = {Exception.class, RuntimeException.class, UsernameNotFoundException.class})
public class AuthenticationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CustomUserDetailsServiceImplementation userDetailsService;
    private final JWTProvider jwtProvider;

    public RegisterResponse registerUser(RegisterRequest request){

        Boolean userExists = userRepository.existsByEmail(request.getEmail());

        if(userExists){
            throw new ConflictingResourcesException("User with email " + request.getEmail() + " already exists");
        }

        String requestedRole = request.getRole() == null ? null : request.getRole().toString();

        if(requestedRole == null || requestedRole.isEmpty()){
            requestedRole = "ROLE_USER";
        }

        else if (!requestedRole.equals("ROLE_USER") && !requestedRole.equals("ROLE_ADMIN")) {
            throw new BadRequestException("Invalid role");
        }

        User user = new User();
        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(UserRoles.valueOf(requestedRole));
        user.setHandle(request.getHandle());
        user.setBio(request.getBio() != null ? request.getBio() : "");

        User savedUser = userRepository.save(user);
        UserDTO savedUserDTO = UserMapper.mapToUserDTO(savedUser);

        Authentication authentication = new UsernamePasswordAuthenticationToken(savedUserDTO.getEmail(),
                savedUserDTO.getPassword());

        SecurityContextHolder.getContext().setAuthentication(authentication);

        String accessToken = jwtProvider.generateAccessToken(authentication);
        String refreshToken = jwtProvider.generateRefreshToken(authentication);

        return new RegisterResponse(accessToken, refreshToken, savedUserDTO);

    }


    public LoginResponse loginUser(LoginRequest request) {
        boolean isUserExists = userRepository.existsByEmail(request.getEmail());
        if (!isUserExists) {
            throw new UnauthorizedAccessException("User with email " + request.getEmail() + " does not exist");
        }

        String email = request.getEmail();
        String password = request.getPassword();

        Authentication authentication = authenticateUser(email, password);

        String accessToken = jwtProvider.generateAccessToken(authentication);
        String refreshToken = jwtProvider.generateRefreshToken(authentication);

        LoginResponse response = new LoginResponse(accessToken, refreshToken);

        return response;
    }

    private Authentication authenticateUser(String email, String password) {
        UserDetails details = userDetailsService.loadUserByUsername(email);

        // if(details == null){
        // throw new BadCredentialsException("Invalid credentials");
        // }

        if (!passwordEncoder.matches(password, details.getPassword())) {
            throw new BadCredentialsException("Invalid password");
        }
        return new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
    }
}
