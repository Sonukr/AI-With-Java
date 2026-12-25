package com.dec.ai.service;

import com.dec.ai.service.dto.AuthRequest;
import com.dec.ai.service.dto.AuthResponse;
import com.dec.ai.service.dto.UserResponse;

public interface AuthService {
    UserResponse register(AuthRequest request);
    AuthResponse login(AuthRequest request);
    void logout(String email);
}
