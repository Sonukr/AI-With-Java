package com.dec.ai.service.impl;

import com.dec.ai.service.dto.AuthRequest;
import com.dec.ai.service.dto.AuthResponse;
import com.dec.ai.service.dto.UserResponse;
import com.dec.ai.entity.Users;
import com.dec.ai.repository.UsersRepository;
import com.dec.ai.security.JwtService;
import com.dec.ai.service.AuthService;
import com.dec.ai.service.constants.UserStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UsersRepository users;
    private final PasswordEncoder passwords;
    private final JwtService jwtService;

    @Override
    public UserResponse register(AuthRequest request) {
        if (users.findByEmail(request.email()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        Users user = new Users();
        user.setEmail(request.email());
        user.setPassword(passwords.encode(request.password()));
        users.save(user);
        log.info("User registered, uuid={}", user.getUuid());
        return new UserResponse(user.getUuid(), user.getEmail(), user.getRole(), user.getStatus().name());
    }

    @Override
    public AuthResponse login(AuthRequest request) {
        Users user = users.findByEmail(request.email())
                .filter(u -> passwords.matches(request.password(), u.getPassword()))
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        log.info("User logged in, uuid={}", user.getUuid());
        return new AuthResponse(jwtService.createToken(user));
    }

    @Override
    public void logout(String email) {
        users.findByEmail(email).ifPresent(user -> {
            user.setTokenVersion(user.getTokenVersion() + 1);
            users.save(user);
            log.info("User logged out, uuid={}", user.getUuid());
        });
    }
}
