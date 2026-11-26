package ro.mycode.onlineshop.users.controller;

import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.mycode.onlineshop.users.dto.UserResponse;
import ro.mycode.onlineshop.users.service.UserQueryService;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserQueryService userQueryService;

    @GetMapping("/me")
    public UserResponse me(Principal principal) {
        return userQueryService.findByEmail(principal.getName());
    }
}
