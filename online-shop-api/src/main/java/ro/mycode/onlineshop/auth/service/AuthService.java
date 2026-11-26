package ro.mycode.onlineshop.auth.service;

import ro.mycode.onlineshop.auth.dto.AuthResponse;
import ro.mycode.onlineshop.auth.dto.LoginRequest;
import ro.mycode.onlineshop.auth.dto.RegisterRequest;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}
