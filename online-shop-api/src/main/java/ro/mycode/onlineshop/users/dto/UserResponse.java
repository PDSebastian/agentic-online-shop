package ro.mycode.onlineshop.users.dto;

import java.util.List;
import ro.mycode.onlineshop.users.model.Role;

public record UserResponse(Long id, String email, String fullName, Role role, List<String> authorities) {
}
