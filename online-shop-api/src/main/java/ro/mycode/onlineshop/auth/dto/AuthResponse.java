package ro.mycode.onlineshop.auth.dto;

import ro.mycode.onlineshop.users.dto.UserResponse;

public record AuthResponse(String token, UserResponse user) {
}
