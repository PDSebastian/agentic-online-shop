package ro.mycode.onlineshop.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.onlineshop.auth.dto.AuthResponse;
import ro.mycode.onlineshop.auth.dto.LoginRequest;
import ro.mycode.onlineshop.auth.dto.RegisterRequest;
import ro.mycode.onlineshop.auth.exceptions.EmailAlreadyUsedException;
import ro.mycode.onlineshop.auth.exceptions.InvalidCredentialsException;
import ro.mycode.onlineshop.security.JwtService;
import ro.mycode.onlineshop.users.mapper.UserMapper;
import ro.mycode.onlineshop.users.model.Role;
import ro.mycode.onlineshop.users.model.User;
import ro.mycode.onlineshop.users.repository.UserRepository;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Override
    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyUsedException(email);
        }
        User saved = userRepository.save(User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .role(Role.CUSTOMER)
                .build());
        return toAuthResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(normalize(request.email()))
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);
        return toAuthResponse(user);
    }

    private AuthResponse toAuthResponse(User user) {
        return new AuthResponse(jwtService.generateToken(user), UserMapper.toResponse(user));
    }

    private String normalize(String email) {
        return email.trim().toLowerCase();
    }
}
