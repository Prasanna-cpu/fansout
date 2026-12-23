package com.spring.fansout.service;


import com.spring.fansout.dto.UserDTO;
import com.spring.fansout.exception.UnauthorizedAccessException;
import com.spring.fansout.jwt.JWTProvider;
import com.spring.fansout.mapper.UserMapper;
import com.spring.fansout.models.User;
import com.spring.fansout.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import com.spring.fansout.exception.ObjectNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = {Exception.class, RuntimeException.class})
public class UserService {

    private final UserRepository userRepository;
    private final JWTProvider provider;

    public UserDTO getUserFromAuth(String jwt){
        if (jwt == null || jwt.trim().isEmpty()) {
            throw new UnauthorizedAccessException("JWT token is empty");
        }

        try {
            String email = provider.getEmailFromToken(jwt);
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new ObjectNotFoundException("User not found"));
            return UserMapper.mapToUserDTO(user);
        } catch (Exception e) {
            if (e instanceof ObjectNotFoundException) {
                throw e;
            }
            throw new UnauthorizedAccessException("Invalid or expired JWT token");
        }
    }

}
