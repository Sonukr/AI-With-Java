package com.dec.ai.service.dto;

import java.util.UUID;

public record UserResponse(UUID uuid, String email, String role, String status) {}
