package com.pilatesdluxe.user.dto;

public record UserResponse(Long id, String name, String email, String phone, String role) {

    // CHANGE: password hash and refresh-token fields deliberately excluded from every API response
    public static UserResponse from(com.pilatesdluxe.user.User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getPhone(), user.getRole().name());
    }
}
