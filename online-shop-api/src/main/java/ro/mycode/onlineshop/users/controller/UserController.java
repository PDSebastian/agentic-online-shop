package ro.mycode.onlineshop.users.controller;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.mycode.onlineshop.users.dto.UserResponse;
import ro.mycode.onlineshop.users.mapper.UserMapper;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @GetMapping("/me")
    public UserResponse me(JwtAuthenticationToken authentication) {
        return UserMapper.toResponse(authentication);
    }
}
